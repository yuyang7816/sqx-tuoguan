package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 账单ID
 */
@Data
public class BillInfoBo {
    @NotNull @Schema(description = "账单ID") private Long billId;
}
