package com.skillswap.interfaces;

import com.skillswap.model.Skill;

/**
 * Custom functional interface for filtering skills using Lambda expressions.
 */
@FunctionalInterface
public interface SkillFilter {
    boolean matches(Skill skill);
}

