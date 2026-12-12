package com.skillswap.util;

import com.skillswap.interfaces.Identifiable;
import com.skillswap.model.Student;
import com.skillswap.model.User;

import java.util.*;
import java.util.function.Predicate;

/**
 * Generic Utilities demonstrating:
 * - Generic classes (RepositoryBox<T>, Pair<K, V>, PagedResult<T>)
 * - Generic methods
 * - Bounded type parameters (<T extends Identifiable>, <T extends Comparable<T>>)
 * - Upper-bounded (? extends User) and lower-bounded (? super Student) wildcards
 * - Diamond operator (<>)
 */
public final class GenericUtils {

    private GenericUtils() {
    }

    /**
     * Type-safe in-memory container restricted to Identifiable domain entities.
     */
    public static class RepositoryBox<T extends Identifiable> {
        private final List<T> items = new ArrayList<>();

        public void add(T item) {
            if (item != null) {
                items.add(item);
            }
        }

        public Optional<T> findById(long id) {
            for (T item : items) {
                if (item.getId() == id) {
                    return Optional.of(item);
                }
            }
            return Optional.empty();
        }

        public List<T> getAll() {
            return Collections.unmodifiableList(items);
        }

        public int size() {
            return items.size();
        }
    }

    /**
     * Generic Pair utility class.
     */
    public static class Pair<K, V> {
        private final K key;
        private final V value;

        public Pair(K key, V value) {
            this.key = key;
            this.value = value;
        }

        public K getKey() { return key; }
        public V getValue() { return value; }

        @Override
        public String toString() {
            return "(" + key + " -> " + value + ")";
        }
    }

    /**
     * Generic paginated result wrapper.
     */
    public static class PagedResult<T> {
        private final List<T> content;
        private final int pageNumber;
        private final int totalItems;

        public PagedResult(List<T> content, int pageNumber, int totalItems) {
            this.content = new ArrayList<>(content);
            this.pageNumber = pageNumber;
            this.totalItems = totalItems;
        }

        public List<T> getContent() { return Collections.unmodifiableList(content); }
        public int getPageNumber() { return pageNumber; }
        public int getTotalItems() { return totalItems; }
    }

    /**
     * Generic bounded method: finds maximum Comparable element in a collection.
     */
    public static <T extends Comparable<T>> Optional<T> findMax(Collection<T> items) {
        if (items == null || items.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Collections.max(items));
    }

    /**
     * Generic bounded method: finds minimum Comparable element in a collection.
     */
    public static <T extends Comparable<T>> Optional<T> findMin(Collection<T> items) {
        if (items == null || items.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Collections.min(items));
    }

    /**
     * Generic method: filters any list using a Predicate functional interface.
     */
    public static <T> List<T> filterList(List<T> source, Predicate<T> predicate) {
        List<T> filtered = new ArrayList<>();
        if (source == null || predicate == null) return filtered;
        for (T item : source) {
            if (predicate.test(item)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    /**
     * Upper-bounded wildcard (? extends User): reads dashboard summaries from Students or Admins.
     */
    public static List<String> collectUserSummaries(List<? extends User> users) {
        List<String> summaries = new ArrayList<>();
        if (users == null) return summaries;
        for (User u : users) {
            summaries.add(u.getDashboardSummary());
        }
        return summaries;
    }

    /**
     * Lower-bounded wildcard (? super Student): copies Student objects into a User or Object list.
     */
    public static void copyStudentsInto(List<Student> source, List<? super Student> destination) {
        if (source == null || destination == null) return;
        for (Student s : source) {
            destination.add(s);
        }
    }
}

