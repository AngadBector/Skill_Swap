package com.skillswap.interfaces;

/**
 * Contract for participants capable of teaching and learning skills in exchanges.
 */
public interface Matchable {
    boolean teaches(String skillName);
    boolean wantsToLearn(String skillName);
}

