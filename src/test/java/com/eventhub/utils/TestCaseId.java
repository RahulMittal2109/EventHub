package com.eventhub.utils;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Links a TestNG method to a row in the Excel test case workbook.
 * <ul>
 *   <li>value - the TC ID (e.g. TC_LOGIN_002). Leave empty for data-driven methods whose
 *       first parameter is the TC ID.</li>
 *   <li>sheet - Functional_TC (default) or API_TC.</li>
 * </ul>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface TestCaseId {
    String value() default "";

    String sheet() default "Functional_TC";
}
