package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ExplanationStatus;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DtoContractTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void validatesLanguageCodesAndNestedCorrections() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String code : List.of("en", "hi", "or")) {
                var request = json.readValue("{\"preferredLanguage\":\"" + code + "\"}", UserPreferenceRequest.class);
                assertTrue(validator.validate(request).isEmpty());
            }
            assertFalse(validator.validate(new UserPreferenceRequest("fr")).isEmpty());
            var invalid = new ObservationCorrectionRequest(null, "Test", " ", null, null, true);
            assertEquals(2, validator.validate(new ObservationUpdateRequest(1, 0L, List.of(invalid))).size());
        }
    }

    @Test
    void retainsPrintedPrecisionAndQualifier() {
        var correction = json.readValue("""
                {"observationId":"10000000-0000-0000-0000-000000000001",
                 "originalTestName":"Synthetic", "rawValue":"<5.00", "reviewed":true}
                """, ObservationCorrectionRequest.class);
        assertEquals("<5.00", correction.rawValue());
    }

    @Test
    void hidesRejectedExplanationContent() {
        var content = new ExplanationContentResponse("Demo", List.of(), List.of(), List.of(), List.of());
        assertThrows(IllegalArgumentException.class, () -> new ExplanationResponse(
                null, null, 1, "en", ExplanationStatus.REJECTED, content, null, null, null));
    }
}
