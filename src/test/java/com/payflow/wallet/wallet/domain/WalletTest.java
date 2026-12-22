package com.payflow.wallet.wallet.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.payflow.wallet.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp(){
        wallet=new Wallet(UUID.randomUUID(),"INR");
    }

    @Test //marks method as executbale test case
    void creditAndDebitUpdateBalance(){
        assertEquals(500L, wallet.credit(500L));
        assertEquals(200L, wallet.debit(300L));
		assertEquals(200L, wallet.getBalance());

    }

    @Test
    void rejectsZeroOrNegativeAmounts(){
        BusinessException creditZero=assertThrows(BusinessException.class, () -> wallet.credit(0L));
        assertEquals(HttpStatus.BAD_REQUEST, creditZero.getHttpStatus());
        assertEquals("INVALID_AMOUNT", creditZero.getErrorCode());

        BusinessException debitNeg=assertThrows(BusinessException.class, ()->wallet.debit(-100L));

        assertEquals(HttpStatus.BAD_REQUEST, debitNeg.getHttpStatus());
		assertEquals("INVALID_AMOUNT", debitNeg.getErrorCode());

    }

    @Test
    void rejectsDebitWhenBalanceIsInsufficient() {
        wallet.credit(100L);

        BusinessException ex = assertThrows(BusinessException.class, () -> wallet.debit(150L));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getHttpStatus());
        assertEquals("INSUFFICIENT_BALANCE", ex.getErrorCode());
        assertEquals(100L, wallet.getBalance());
    }

    @Test
    void rejectsOperationsWhenWalletIsNotActive() {
        wallet.credit(500L);
        wallet.changeStatus(WalletStatus.FROZEN);

        BusinessException frozenCredit = assertThrows(BusinessException.class, () -> wallet.credit(100L));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, frozenCredit.getHttpStatus());
        assertEquals("WALLET_NOT_ACTIVE", frozenCredit.getErrorCode());

        BusinessException frozenDebit = assertThrows(BusinessException.class, () -> wallet.debit(100L));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, frozenDebit.getHttpStatus());
        assertEquals("WALLET_NOT_ACTIVE", frozenDebit.getErrorCode());

        wallet.changeStatus(WalletStatus.CLOSED);
        BusinessException closedCredit = assertThrows(BusinessException.class, () -> wallet.credit(100L));
        assertEquals("WALLET_NOT_ACTIVE", closedCredit.getErrorCode());
        assertEquals(500L, wallet.getBalance());
    }

    @Test
    void rejectsCreditOverflow() {
        wallet.credit(Long.MAX_VALUE);

        assertThrows(ArithmeticException.class, () -> wallet.credit(1L));
        assertEquals(Long.MAX_VALUE, wallet.getBalance());
    }

    
}
