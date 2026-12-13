package com.example.ticketbooking.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ticketbooking.common.ApiException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.http.HttpStatus;

/** Small helper so unit tests can say "this call fails with HTTP 409" in one line. */
public final class ApiAssertions {

    private ApiAssertions() {
    }

    public static void assertApiException(ThrowingCallable call, HttpStatus expectedStatus) {
        assertThatThrownBy(call)
                .isInstanceOf(ApiException.class)
                .extracting(error -> ((ApiException) error).getStatus())
                .isEqualTo(expectedStatus);
    }
}
