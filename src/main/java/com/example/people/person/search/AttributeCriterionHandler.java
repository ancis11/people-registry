package com.example.people.person.search;

import com.example.people.person.model.Person;
import com.example.people.person.strategy.PersonTypeRegistry;
import com.example.people.person.strategy.PersonTypeStrategy;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.SingularAttribute;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Builds search criteria automatically from the JPA metamodel of {@link Person} and of every registered
 * person type. A new type's attributes become searchable without any code change:
 * <ul>
 *     <li>text attribute {@code x}: {@code ?x=value} (contains, ignore case)</li>
 *     <li>number / date attribute {@code x}: {@code ?xFrom=..&xTo=..} (inclusive range)</li>
 *     <li>enum / boolean attribute {@code x}: {@code ?x=value} (exact)</li>
 * </ul>
 * Attributes of a subtype are matched with a subquery on that subtype, so e.g. {@code currentSalaryFrom}
 * returns only employees. If several types declare an attribute with the same name, any of them matches.
 */
@Component
public class AttributeCriterionHandler {

    static final String FROM_SUFFIX = "From";
    static final String TO_SUFFIX = "To";
    private static final Set<String> EXCLUDED_ATTRIBUTES = Set.of("version");

    private enum Operation { CONTAINS, EQUALS, GREATER_OR_EQUAL, LESS_OR_EQUAL }

    private record Target(Class<? extends Person> owner, String attribute, Class<?> javaType, Operation operation) {
    }

    private final Map<String, List<Target>> targetsByKey;

    public AttributeCriterionHandler(EntityManagerFactory entityManagerFactory, PersonTypeRegistry typeRegistry) {
        Metamodel metamodel = entityManagerFactory.getMetamodel();
        Map<String, List<Target>> targets = new TreeMap<>();
        register(targets, Person.class, metamodel.entity(Person.class).getDeclaredSingularAttributes());
        for (PersonTypeStrategy<?, ?, ?, ?> strategy : typeRegistry.all()) {
            register(targets, strategy.entityClass(), metamodel.entity(strategy.entityClass()).getDeclaredSingularAttributes());
        }
        this.targetsByKey = Collections.unmodifiableMap(targets);
    }

    public Set<String> keys() {
        return targetsByKey.keySet();
    }

    public boolean supports(String key) {
        return targetsByKey.containsKey(key);
    }

    public SearchCondition parse(String key, String rawValue) {
        List<SearchCondition> conditions = targetsByKey.get(key).stream()
                .map(target -> toCondition(target, SearchValues.parse(key, rawValue, target.javaType())))
                .toList();
        if (conditions.size() == 1) {
            return conditions.get(0);
        }
        return (root, query, cb) -> cb.or(conditions.stream()
                .map(condition -> condition.toPredicate(root, query, cb))
                .toArray(Predicate[]::new));
    }

    private static void register(Map<String, List<Target>> targets, Class<? extends Person> owner,
                                 Set<? extends SingularAttribute<?, ?>> attributes) {
        for (SingularAttribute<?, ?> attribute : attributes) {
            if (attribute.getPersistentAttributeType() != Attribute.PersistentAttributeType.BASIC
                    || attribute.isVersion()
                    || EXCLUDED_ATTRIBUTES.contains(attribute.getName())) {
                continue;
            }
            Class<?> javaType = attribute.getJavaType();
            SearchValues.Kind kind = SearchValues.kindOf(javaType);
            if (kind == null) {
                continue;
            }
            String name = attribute.getName();
            switch (kind) {
                case TEXT -> add(targets, name, new Target(owner, name, javaType, Operation.CONTAINS));
                case EXACT -> add(targets, name, new Target(owner, name, javaType, Operation.EQUALS));
                case RANGE -> {
                    add(targets, name + FROM_SUFFIX, new Target(owner, name, javaType, Operation.GREATER_OR_EQUAL));
                    add(targets, name + TO_SUFFIX, new Target(owner, name, javaType, Operation.LESS_OR_EQUAL));
                }
            }
        }
    }

    private static void add(Map<String, List<Target>> targets, String key, Target target) {
        targets.computeIfAbsent(key, k -> new ArrayList<>()).add(target);
    }

    private static SearchCondition toCondition(Target target, Object value) {
        if (target.owner() == Person.class) {
            return (root, query, cb) -> predicate(cb, root.get(target.attribute()), target.operation(), value);
        }
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<? extends Person> subtype = subquery.from(target.owner());
            subquery.select(subtype.<Long>get("id"))
                    .where(predicate(cb, subtype.get(target.attribute()), target.operation(), value));
            return root.get("id").in(subquery);
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Predicate predicate(CriteriaBuilder cb, Path<?> path, Operation operation, Object value) {
        return switch (operation) {
            case CONTAINS -> cb.like(cb.lower((Expression<String>) path),
                    "%" + escapeLike(((String) value).toLowerCase(Locale.ROOT)) + "%", '\\');
            case EQUALS -> cb.equal(path, value);
            case GREATER_OR_EQUAL -> cb.greaterThanOrEqualTo((Expression<Comparable>) path, (Comparable) value);
            case LESS_OR_EQUAL -> cb.lessThanOrEqualTo((Expression<Comparable>) path, (Comparable) value);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
