package com.towinly.emergency.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * What one SOS did, as plain facts for the screens to put into words: how many
 * emergency contacts were texted out of how many, and whether family can see it.
 * message is set only on a refusal (nobody was reached), for callers that read
 * nothing else.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SosResponse(int contactsTexted, int contactsTotal, boolean familyAlerted, String message) {
}
