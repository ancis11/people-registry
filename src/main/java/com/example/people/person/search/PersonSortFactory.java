package com.example.people.person.search;

import com.example.people.person.model.Person;
import com.example.people.person.strategy.PersonTypeRegistry;
import com.example.people.person.strategy.PersonTypeStrategy;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.SingularAttribute;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Sorting for the search endpoint, built from the same JPA metamodel as the search criteria, so a new type's
 * attributes are sortable without any code change.
 * <p>
 * Spring Data can only sort by attributes of {@link Person}, so the whole sort is applied here instead:
 * a common attribute is a plain column, a type specific one is read through {@code treat()} on that type
 * (people of other types have no value there). People without a value always go last, in both directions,
 * so {@code sort=currentSalary,desc} lists employees first. The id is added as the last order to keep pages
 * stable when values repeat.
 */
@Component
public class PersonSortFactory {

    private static final String ID = "id";

    private final Map<String, List<Class<? extends Person>>> ownersByAttribute;

    public PersonSortFactory(EntityManagerFactory entityManagerFactory, PersonTypeRegistry typeRegistry) {
        Metamodel metamodel = entityManagerFactory.getMetamodel();
        Map<String, List<Class<? extends Person>>> owners = new TreeMap<>();
        register(owners, Person.class, metamodel.entity(Person.class).getDeclaredSingularAttributes());
        for (PersonTypeStrategy<?, ?, ?, ?> strategy : typeRegistry.all()) {
            register(owners, strategy.entityClass(), metamodel.entity(strategy.entityClass()).getDeclaredSingularAttributes());
        }
        this.ownersByAttribute = Collections.unmodifiableMap(owners);
    }

    public Set<String> sortableFields() {
        return ownersByAttribute.keySet();
    }

    /**
     * Validates the sort up front (an unknown field is a 400 before any query runs) and returns
     * a specification that only adds the ORDER BY.
     */
    public Specification<Person> create(Sort sort) {
        for (Sort.Order order : sort) {
            if (!ownersByAttribute.containsKey(order.getProperty())) {
                throw new InvalidSearchCriteriaException("Cannot sort by '%s'. Sortable fields: %s"
                        .formatted(order.getProperty(), sortableFields()));
            }
        }
        return (root, query, cb) -> {
            // the count query needs no ORDER BY
            if (!Long.class.equals(query.getResultType())) {
                query.orderBy(toOrders(sort, root, (HibernateCriteriaBuilder) cb));
            }
            return null;
        };
    }

    private List<Order> toOrders(Sort sort, Root<Person> root, HibernateCriteriaBuilder cb) {
        List<Order> orders = new ArrayList<>();
        boolean sortedById = false;
        for (Sort.Order order : sort) {
            Expression<?> value = valueOf(order.getProperty(), root, cb);
            if (order.isIgnoreCase() && String.class.equals(value.getJavaType())) {
                value = cb.lower(value.as(String.class));
            }
            orders.add(order.isAscending() ? cb.asc(value, false) : cb.desc(value, false));
            sortedById |= order.getProperty().equals(ID);
        }
        if (!sortedById) {
            orders.add(cb.asc(root.get(ID)));
        }
        return orders;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Expression<?> valueOf(String attribute, Root<Person> root, CriteriaBuilder cb) {
        List<Class<? extends Person>> owners = ownersByAttribute.get(attribute);
        if (owners.contains(Person.class)) {
            return root.get(attribute);
        }
        // if several types declare the same attribute, each person has a value in at most one of them
        CriteriaBuilder.Coalesce coalesce = cb.coalesce();
        for (Class<? extends Person> owner : owners) {
            Root<? extends Person> subtype = cb.treat(root, (Class) owner);
            if (owners.size() == 1) {
                return subtype.get(attribute);
            }
            coalesce.value(subtype.get(attribute));
        }
        return coalesce;
    }

    private static void register(Map<String, List<Class<? extends Person>>> owners, Class<? extends Person> owner,
                                 Set<? extends SingularAttribute<?, ?>> attributes) {
        for (SingularAttribute<?, ?> attribute : attributes) {
            if (attribute.getPersistentAttributeType() == Attribute.PersistentAttributeType.BASIC
                    && !attribute.isVersion()
                    && Comparable.class.isAssignableFrom(wrap(attribute.getJavaType()))) {
                owners.computeIfAbsent(attribute.getName(), name -> new ArrayList<>()).add(owner);
            }
        }
    }

    private static Class<?> wrap(Class<?> type) {
        return type.isPrimitive() ? java.lang.invoke.MethodType.methodType(type).wrap().returnType() : type;
    }
}
