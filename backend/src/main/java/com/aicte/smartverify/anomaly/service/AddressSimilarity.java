package com.aicte.smartverify.anomaly.service;

import java.util.*;
import java.util.stream.Collectors;

final class AddressSimilarity {
    private static Set<String> tokens(String value) {
        var words = new HashSet<>(Arrays.asList(InstitutionNames.normalize(value)
                .replaceAll("\\brd\\b", "road").replaceAll("\\bst\\b", "street")
                .split("[^\\p{L}\\p{M}\\p{N}]+")));
        words.remove("");
        return words;
    }

    private static Set<String> numbers(Set<String> words) {
        return words.stream().filter(w -> w.chars().anyMatch(Character::isDigit)).collect(Collectors.toSet());
    }

    static boolean matches(String left, String right) {
        var a = tokens(left);
        var b = tokens(right);
        if (a.isEmpty() || !numbers(a).equals(numbers(b))) return false;
        var union = new HashSet<>(a);
        union.addAll(b);
        a.retainAll(b);
        return a.size() >= 0.8 * union.size();
    }
}
