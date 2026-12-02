package use_case.view_networth;

import java.math.BigDecimal;

/** The net worth that was just calculated and saved. */
public record SaveNetworthOutputData(String userId, String userName, BigDecimal networth) {
}
