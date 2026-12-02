package com.marlohowe.cmdpal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

public class CalculatorTest {
    @Test
    public void respectsOperatorPrecedenceAndParentheses() {
        assertEquals(14.0, Calculator.evaluate("2 + 3 * 4"), 0.000001);
        assertEquals(20.0, Calculator.evaluate("(2 + 3) * 4"), 0.000001);
        assertEquals(8.0, Calculator.evaluate("2 ** 3"), 0.000001);
        assertEquals(2.0, Calculator.evaluate("7 // 3"), 0.000001);
        assertEquals(2.0, Calculator.evaluate("-7 % 3"), 0.000001);
    }

    @Test
    public void supportsUnarySignsAndDecimals() {
        assertEquals(-1.25, Calculator.evaluate("-(2.5 / 2)"), 0.000001);
    }

    @Test
    public void rejectsUnsupportedSyntaxAndDivisionByZero() {
        assertRejected("1 + open()");
        assertRejected("4 / (2 - 2)");
        assertRejected("1 + 2 xyz");
        assertRejected("2 ** 13");
    }

    private void assertRejected(String expression) {
        try {
            Calculator.evaluate(expression);
            fail("Expected the expression to be rejected: " + expression);
        } catch (IllegalArgumentException expected) {
            // Expected for invalid calculator input.
        }
    }
}
