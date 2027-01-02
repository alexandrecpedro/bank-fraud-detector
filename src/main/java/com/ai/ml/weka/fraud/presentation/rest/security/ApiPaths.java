package com.ai.ml.weka.fraud.presentation.rest.security;

/** Paths of the API, shared by the controllers, the security components and the tests. */
public final class ApiPaths {

    public static final String API = "/api";
    private static final String V1 = API + "/v1";

    public static final String AUTH = V1 + "/auth";
    public static final String LOGIN = AUTH + "/login";
    public static final String LOGOUT = AUTH + "/logout";

    public static final String FRAUD = V1 + "/fraud";
    public static final String PREDICTIONS = FRAUD + "/predictions";
    public static final String ANALYSES = FRAUD + "/analyses";
    public static final String REPORT = FRAUD + "/report";

    public static final String MODEL = FRAUD + "/model";
    public static final String TRAINING = MODEL + "/training";
    public static final String LATEST_EVALUATION = MODEL + "/evaluation";
    public static final String EVALUATIONS = MODEL + "/evaluations";

    public static final String ACTUATOR_HEALTH = "/actuator/health";
    public static final String HEALTH = ACTUATOR_HEALTH + "/**";
    public static final String METRICS = "/actuator/metrics";

    public static final String API_DOCS = "/v3/api-docs";
    public static final String SWAGGER_UI = "/swagger-ui";
    public static final String SWAGGER_UI_PAGE = SWAGGER_UI + ".html";

    private ApiPaths() {
    }
}
