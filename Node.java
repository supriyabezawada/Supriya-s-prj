package SCWEP;
import java.util.*;
// Abstract Node for AST (Interpreter pattern)
abstract class Node {
    abstract double evaluate(Map<String, Double> variables);
}
// Operator interface (Strategy pattern)
interface Operator {
    double apply(double a, double b);
    int precedence();
    boolean isLeftAssociative();
}
// Function interface (Factory pattern)
interface Function {
    double apply(double... args);
}