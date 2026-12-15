package kr.ansimcall.lab.common.util;

import kr.ansimcall.lab.common.exception.BusinessException;
import kr.ansimcall.lab.common.exception.ErrorCode;
import kr.ansimcall.lab.phone.entity.LineType;

import java.util.regex.Pattern;

public final class PhoneNumberNormalizer {

    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");
    private static final Pattern E164_KR = Pattern.compile("^\\+82[1-9][0-9]{7,9}$");

    private PhoneNumberNormalizer() {
    }

    public static NormalizedPhone normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_PHONE_NUMBER, "전화번호가 비어 있습니다.");
        }

        String digits = toNationalDigits(raw);
        if (digits.length() < 8 || digits.length() > 11) {
            throw new BusinessException(ErrorCode.INVALID_PHONE_NUMBER);
        }

        LineType lineType = detectLineType(digits);
        String canonical = formatCanonical(digits);
        String e164 = toE164(digits);

        // basic sanity check
        if (!E164_KR.matcher(e164).matches()) {
            // allow some domestic special numbers that may not map neatly; keep canonical but mark unknown
            if (lineType == LineType.UNKNOWN) {
                throw new BusinessException(ErrorCode.INVALID_PHONE_NUMBER);
            }
        }

        return new NormalizedPhone(canonical, e164, lineType);
    }

    private static String toNationalDigits(String raw) {
        String trimmed = raw.trim();
        String digits = NON_DIGIT.matcher(trimmed).replaceAll("");

        if (trimmed.startsWith("+")) {
            // +82...
            if (digits.startsWith("82")) {
                return "0" + digits.substring(2);
            }
            throw new BusinessException(ErrorCode.INVALID_PHONE_NUMBER, "지원하지 않는 국가 번호입니다.");
        }

        if (digits.startsWith("82") && digits.length() >= 10 && digits.length() <= 12) {
            // e.g. 82233908201
            return "0" + digits.substring(2);
        }

        return digits;
    }

    private static LineType detectLineType(String digits) {
        if (digits.startsWith("010") || digits.startsWith("011") || digits.startsWith("016")
                || digits.startsWith("017") || digits.startsWith("018") || digits.startsWith("019")) {
            return LineType.MOBILE;
        }
        if (digits.startsWith("070")) {
            return LineType.VOIP;
        }
        if (digits.startsWith("080")) {
            return LineType.TOLL_FREE;
        }
        if (digits.startsWith("02") || digits.startsWith("03") || digits.startsWith("04")
                || digits.startsWith("05") || digits.startsWith("06")) {
            return LineType.LANDLINE;
        }
        // 15xx/16xx/18xx representative numbers - treat as landline/business line
        if (digits.startsWith("1") && digits.length() == 8) {
            return LineType.LANDLINE;
        }
        return LineType.UNKNOWN;
    }

    private static String formatCanonical(String digits) {
        // Seoul (02)
        if (digits.startsWith("02")) {
            String rest = digits.substring(2);
            if (rest.length() == 7) {
                return "02-" + rest.substring(0, 3) + "-" + rest.substring(3);
            }
            if (rest.length() == 8) {
                return "02-" + rest.substring(0, 4) + "-" + rest.substring(4);
            }
        }

        // Mobile / VOIP / 3-digit area codes (0xx)
        if (digits.length() == 11) {
            return digits.substring(0, 3) + "-" + digits.substring(3, 7) + "-" + digits.substring(7);
        }
        if (digits.length() == 10) {
            String prefix = digits.substring(0, 3);
            // 010 style is not 10 digits, but some landlines are 0xx-xxx-xxxx
            if (digits.startsWith("02")) {
                // handled above
            }
            return prefix + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
        }
        if (digits.length() == 9 && digits.startsWith("02")) {
            return "02-" + digits.substring(2, 5) + "-" + digits.substring(5);
        }
        if (digits.length() == 8) {
            return digits.substring(0, 4) + "-" + digits.substring(4);
        }

        // fallback: return digits as-is
        return digits;
    }

    private static String toE164(String nationalDigits) {
        return "+82" + nationalDigits.substring(1);
    }

    public record NormalizedPhone(String canonical, String e164, LineType lineType) {
    }
}
