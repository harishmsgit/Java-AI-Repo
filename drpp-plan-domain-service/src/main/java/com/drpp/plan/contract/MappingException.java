package com.drpp.plan.contract;

/** A request does not satisfy schemaMapping.json. Returned to the UI as 400. */
public class MappingException extends RuntimeException {
    public MappingException(String message) {
        super(message);
    }
}
