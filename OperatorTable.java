package SCWEP;
import java.util.*;
// OperatorTable (Singleton, Strategy)
class OperatorTable {
    private static OperatorTable instance;
    private Map<String, Operator> operators = new HashMap<>();
    private OperatorTable() {
        operators.put("+", new Operator() {
            public double apply(double a, double b) { return a + b; }
            public int precedence() { return 1; }
            public boolean isLeftAssociative() { return true; }
        });
        operators.put("-", new Operator() {
            public double apply(double a, double b) { return a - b; }
            public int precedence() { return 1; }
            public boolean isLeftAssociative() { return true; }
        });
        operators.put("*", new Operator() {
            public double apply(double a, double b) { return a * b; }
            public int precedence() { return 2; }
            public boolean isLeftAssociative() { return true; }
        });
        operators.put("/", new Operator() {
            public double apply(double a, double b) { return a / b; }
            public int precedence() { return 2; }
            public boolean isLeftAssociative() { return true; }
        });
        operators.put("^", new Operator() {
            public double apply(double a, double b) { return Math.pow(a, b); }
            public int precedence() { return 3; }
            public boolean isLeftAssociative() { return false; }
        });
    }
    public static OperatorTable getInstance() {
        if (instance == null) instance = new OperatorTable();
        return instance;
    }
    public Operator get(String op) { return operators.get(op); }
    public boolean isOperator(String token) { return operators.containsKey(token); }
}