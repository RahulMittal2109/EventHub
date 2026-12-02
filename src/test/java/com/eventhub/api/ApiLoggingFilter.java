package com.eventhub.api;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Logs method, URL, status and time of every API call. Bodies are not logged, so tokens stay out of the logs. */
public class ApiLoggingFilter implements Filter {

    private static final Logger LOG = LogManager.getLogger("API");

    @Override
    public Response filter(FilterableRequestSpecification request, FilterableResponseSpecification response,
                           FilterContext context) {
        Response result = context.next(request, response);
        LOG.info("{} {} -> {} ({} ms)", request.getMethod(), request.getURI(), result.getStatusCode(), result.getTime());
        return result;
    }
}
