package com.ccm.user.user;

/**
 * PENDING_ACTIVATION: invited, onboarding checks not finished (for example TPA agreement, FP licence check).
 * ACTIVE: may sign in. SUSPENDED: temporarily blocked. DISABLED: left the platform.
 */
public enum UserStatus { PENDING_ACTIVATION, ACTIVE, SUSPENDED, DISABLED }
