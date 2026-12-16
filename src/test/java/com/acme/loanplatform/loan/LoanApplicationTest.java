package com.acme.loanplatform.loan;

import com.acme.loanplatform.user.AppUser;
import com.acme.loanplatform.user.Role;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class LoanApplicationTest {

    private LoanApplication newLoan() {
        AppUser customer = new AppUser(
                "Test Customer",
                "customer@example.com",
                "already-hashed-password",
                Role.CUSTOMER
        );
        return new LoanApplication(customer, new BigDecimal("250000.00"), 36, "Home renovation");
    }

    @Test
    void pendingLoanCanMoveToUnderReview() {
        LoanApplication loan = newLoan();

        loan.changeStatus(LoanStatus.UNDER_REVIEW);

        assertEquals(LoanStatus.UNDER_REVIEW, loan.getStatus());
    }

    @Test
    void underReviewLoanCanBeApproved() {
        LoanApplication loan = newLoan();
        loan.changeStatus(LoanStatus.UNDER_REVIEW);

        loan.changeStatus(LoanStatus.APPROVED);

        assertEquals(LoanStatus.APPROVED, loan.getStatus());
    }

    @Test
    void approvedLoanCannotBeRejectedLater() {
        LoanApplication loan = newLoan();
        loan.changeStatus(LoanStatus.UNDER_REVIEW);
        loan.changeStatus(LoanStatus.APPROVED);

        assertThrows(
                IllegalStateException.class,
                () -> loan.changeStatus(LoanStatus.REJECTED)
        );
    }

    @Test
    void pendingLoanCannotBeApprovedDirectly() {
        LoanApplication loan = newLoan();

        assertThrows(
                IllegalStateException.class,
                () -> loan.changeStatus(LoanStatus.APPROVED)
        );
    }
}
