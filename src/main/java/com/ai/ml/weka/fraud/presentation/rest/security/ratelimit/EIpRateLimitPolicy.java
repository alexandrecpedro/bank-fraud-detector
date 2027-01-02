package com.ai.ml.weka.fraud.presentation.rest.security.ratelimit;

/**
 * Groups of routes that share a limit of requests per IP address.
 */
public enum EIpRateLimitPolicy {

    LOGIN,
    SESSION,
    HEALTH,
    DEFAULT
}
