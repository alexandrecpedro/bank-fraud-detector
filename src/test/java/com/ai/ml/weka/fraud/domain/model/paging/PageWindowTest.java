package com.ai.ml.weka.fraud.domain.model.paging;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

public class PageWindowTest {
    @ParameterizedTest
    @CsvSource({"1, 1", "1, 20", "7, 100", "21474836, 100"})
    void acceptsValuesWithinTheLimits(int page, int size) {
        PageWindow pageWindow = new PageWindow(page, size);

        assertThat(pageWindow.page()).isEqualTo(page);
        assertThat(pageWindow.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @CsvSource({
        "0, 20, Page, 21474836",
        "-1, 20, Page, 21474836",
        "21474837, 20, Page, 21474836",
        "1, 0, Size, 100",
        "1, 101, Size, 100"
    })
    void rejectsValuesOutsideTheLimits(int page, int size, String field, int max) {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new PageWindow(page, size))
            .withMessage(EErrorMessage.PAGE_OUT_OF_RANGE.message(field, max));
    }
}
