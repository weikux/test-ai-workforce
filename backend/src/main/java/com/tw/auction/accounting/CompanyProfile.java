package com.tw.auction.accounting;

import com.tw.auction.foundation.BusinessRule;
import lombok.Getter;
import lombok.Setter;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Getter @Setter
public class CompanyProfile {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private String name;
    private String taxCode;
    private String address;
    private String logo;
    private String fiscalYearStart;

    int validate() {
        List<String> errors = new ArrayList<>();
        if (name == null || name.isBlank() || name.length() > 255) {
            errors.add("Tên công ty bắt buộc và tối đa 255 ký tự");
        }
        if (address == null || address.isBlank() || address.length() > 1000) {
            errors.add("Địa chỉ bắt buộc và tối đa 1000 ký tự");
        }
        if (taxCode == null || !taxCode.matches("[0-9]{10}(-?(?!000)[0-9]{3})?")) {
            errors.add("Mã số thuế không hợp lệ");
        }
        if (fiscalYearStart == null || !fiscalYearStart.matches("(0[1-9]|1[0-2])-01")) {
            errors.add("Năm tài chính phải bắt đầu vào ngày đầu tháng");
        }
        if (logo != null && !validImage(logo)) {
            errors.add("Logo phải là ảnh hợp lệ tối đa 5 MB");
        }
        BusinessRule.require(errors.isEmpty(), String.join(". ", errors));
        return Integer.parseInt(fiscalYearStart.substring(0, 2));
    }

    private static boolean validImage(String url) {
        int comma = url.indexOf(',');
        if (comma < 0 || comma > 40 || url.length() - comma > 4 * ((MAX_BYTES + 2) / 3) + 1
                || !url.substring(0, comma).matches("data:image/(jpeg|png|gif|bmp);base64")) {
            return false;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(url.substring(comma + 1));
            if (bytes.length > MAX_BYTES) {
                return false;
            }
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    return false;
                }
                var reader = readers.next();
                try {
                    reader.setInput(input);
                    return reader.getFormatName().equalsIgnoreCase(url.substring(11, comma - 7))
                            && (long) reader.getWidth(0) * reader.getHeight(0) <= 25_000_000
                            && reader.read(0) != null;
                } finally {
                    reader.dispose();
                }
            }
        } catch (IllegalArgumentException | IOException invalidImage) {
            return false;
        }
    }
}
