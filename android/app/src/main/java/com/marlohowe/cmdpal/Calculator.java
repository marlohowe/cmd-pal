package com.marlohowe.cmdpal;

final class Calculator {
    private final String input;
    private int position;
    private int nodes;
    private int parenthesisDepth;

    private Calculator(String input) {
        this.input = input;
    }

    static double evaluate(String expression) {
        if (expression == null || expression.length() > 128) {
            throw new IllegalArgumentException("Enter a shorter arithmetic expression.");
        }
        Calculator parser = new Calculator(expression);
        double result = parser.expression();
        parser.skipWhitespace();
        if (parser.position != expression.length() || !Double.isFinite(result)
                || Math.abs(result) > 1e100) {
            throw new IllegalArgumentException("Result is outside the supported range.");
        }
        return result;
    }

    private double expression() {
        double value = term();
        while (true) {
            skipWhitespace();
            if (take('+')) {
                countNode();
                value += term();
            } else if (take('-')) {
                countNode();
                value -= term();
            } else {
                return value;
            }
        }
    }

    private double term() {
        double value = unary();
        while (true) {
            skipWhitespace();
            if (take('*')) {
                countNode();
                value *= unary();
            } else if (position + 1 < input.length()
                    && input.charAt(position) == '/'
                    && input.charAt(position + 1) == '/') {
                position += 2;
                countNode();
                double divisor = unary();
                if (divisor == 0) {
                    throw new IllegalArgumentException("Cannot divide by zero.");
                }
                value = Math.floor(value / divisor);
            } else if (take('/')) {
                countNode();
                double divisor = unary();
                if (divisor == 0) {
                    throw new IllegalArgumentException("Cannot divide by zero.");
                }
                value /= divisor;
            } else if (take('%')) {
                countNode();
                double divisor = unary();
                if (divisor == 0) {
                    throw new IllegalArgumentException("Cannot divide by zero.");
                }
                value %= divisor;
                if (value != 0 && (value < 0) != (divisor < 0)) {
                    value += divisor;
                }
            } else {
                return value;
            }
        }
    }

    private double unary() {
        skipWhitespace();
        if (take('+')) {
            countNode();
            return unary();
        }
        if (take('-')) {
            countNode();
            return -unary();
        }
        return power();
    }

    private double power() {
        double value = primary();
        skipWhitespace();
        if (position + 1 < input.length()
                && input.charAt(position) == '*'
                && input.charAt(position + 1) == '*') {
            position += 2;
            countNode();
            double exponent = unary();
            if (Math.abs(exponent) > 12 || Math.abs(value) > 1e12) {
                throw new IllegalArgumentException("Exponent or base is too large.");
            }
            return Math.pow(value, exponent);
        }
        return value;
    }

    private double primary() {
        skipWhitespace();
        if (take('(')) {
            countNode();
            parenthesisDepth++;
            if (parenthesisDepth > 10) {
                throw new IllegalArgumentException("Expression is too complex.");
            }
            double value = expression();
            skipWhitespace();
            if (!take(')')) {
                throw new IllegalArgumentException("Missing closing parenthesis.");
            }
            parenthesisDepth--;
            return value;
        }

        int start = position;
        boolean digits = false;
        while (position < input.length() && isAsciiDigit(input.charAt(position))) {
            position++;
            digits = true;
        }
        if (position < input.length() && input.charAt(position) == '.') {
            position++;
            while (position < input.length() && isAsciiDigit(input.charAt(position))) {
                position++;
                digits = true;
            }
        }
        if (!digits) {
            throw new IllegalArgumentException("Expected a number.");
        }
        countNode();
        return Double.parseDouble(input.substring(start, position));
    }

    private void countNode() {
        nodes++;
        if (nodes > 40) {
            throw new IllegalArgumentException("Expression is too complex.");
        }

        private boolean isAsciiDigit(char value) {
            return value >= '0' && value <= '9';
        }
    }

    private boolean take(char expected) {
        if (position < input.length() && input.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void skipWhitespace() {
        while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
            position++;
        }
    }
}
