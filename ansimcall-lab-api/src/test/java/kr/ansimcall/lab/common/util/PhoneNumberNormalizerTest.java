package kr.ansimcall.lab.common.util;

import kr.ansimcall.lab.phone.entity.LineType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumberNormalizerTest {

    @Test
    void normalizesSeoulNumberWithSpaces() {
        PhoneNumberNormalizer.NormalizedPhone result = PhoneNumberNormalizer.normalize("02 3390 8201");

        assertThat(result.canonical()).isEqualTo("02-3390-8201");
        assertThat(result.e164()).isEqualTo("+82233908201");
        assertThat(result.lineType()).isEqualTo(LineType.LANDLINE);
    }

    @Test
    void normalizesSeoulNumberWithDashes() {
        PhoneNumberNormalizer.NormalizedPhone result = PhoneNumberNormalizer.normalize("02-3390-8201");

        assertThat(result.canonical()).isEqualTo("02-3390-8201");
    }

    @Test
    void normalizesCompactNationalNumber() {
        PhoneNumberNormalizer.NormalizedPhone result = PhoneNumberNormalizer.normalize("0233908201");

        assertThat(result.canonical()).isEqualTo("02-3390-8201");
        assertThat(result.e164()).isEqualTo("+82233908201");
    }

    @Test
    void normalizesInternationalKoreanNumber() {
        PhoneNumberNormalizer.NormalizedPhone result = PhoneNumberNormalizer.normalize("+82233908201");

        assertThat(result.canonical()).isEqualTo("02-3390-8201");
        assertThat(result.e164()).isEqualTo("+82233908201");
    }

    @Test
    void detectsVoipAndMobile() {
        assertThat(PhoneNumberNormalizer.normalize("070-1234-5678").lineType()).isEqualTo(LineType.VOIP);
        assertThat(PhoneNumberNormalizer.normalize("01012345678").lineType()).isEqualTo(LineType.MOBILE);
    }

    @Test
    void rejectsInvalidNumber() {
        assertThatThrownBy(() -> PhoneNumberNormalizer.normalize("abc"))
                .isInstanceOf(RuntimeException.class);
    }
}
