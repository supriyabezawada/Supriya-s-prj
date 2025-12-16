package SCWEP;
import java.util.*;
import java.util.regex.*;
// Tokenization and Parsing
class ExpressionParser {
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\s*([a-zA-Z_][a-zA-Z0-9_]*|\\d+\\.?\\d*|[-+*/^()])\\s*");
    public static List<String> tokenize(String expr) throws SyntaxErrorException {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(expr);
        while (matcher.find()) {
            tokens.add(matcher.group(1));
        }
        if (!tokens.isEmpty() && !isBalanced(tokens)) throw new SyntaxErrorException("Unbalanced parentheses");
        return tokens;
    }
    private static boolean isBalanced(List<String> tokens) {
        int count = 0;
        for (String t : tokens) {
            if ("(".equals(t)) count++;
            else if (")".equals(t)) count--;
            if (count < 0) return false;
        }
        return count == 0;
    }
    // Shunting-Yard to RPN
    public static List<String> toRPN(List<String> tokens) throws SyntaxErrorException {
        List<String> output = new ArrayList<>();
        Stack<String> operators = new Stack<>();
        OperatorTable opTable = OperatorTable.getInstance();
        FunctionRegistry funcReg = FunctionRegistry.getInstance();
        for (String token : tokens) {
            if (isNumber(token)) {
                output.add(token);
            } else if (funcReg.isFunction(token)) {
                operators.push(token);
            } else if (opTable.isOperator(token)) {
                while (!operators.isEmpty() && opTable.isOperator(operators.peek())) {
                    Operator o1 = opTable.get(operators.peek());
                    Operator o2 = opTable.get(token);
                    if ((o1.isLeftAssociative() && o1.precedence() >= o2.precedence()) ||
                        (!o1.isLeftAssociative() && o1.precedence() > o2.precedence())) {
                        output.add(operators.pop());
                    } else break;
                }
                operators.push(token);
            } else if ("(".equals(token)) {
                operators.push(token);
            } else if (")".equals(token)) {
                while (!operators.isEmpty() && !"(".equals(operators.peek())) {
                    output.add(operators.pop());
                }
                if (!operators.isEmpty() && "(".equals(operators.peek())) operators.pop();
                if (!operators.isEmpty() && funcReg.isFunction(operators.peek())) output.add(operators.pop());
            } else {
                // Variable or unknown
                output.add(token);
            }
        }
        while (!operators.isEmpty()) {
            String op = operators.pop();
            if ("(".equals(op) || ")".equals(op)) throw new SyntaxErrorException("Mismatched parentheses");
            output.add(op);
        }
        return output;
    }
    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    // Evaluate RPN with stack
    public static double evaluateRPN(List<String> rpn, Map<String, Double> variables) throws Exception {
        Stack<Double> stack = new Stack<>();
        OperatorTable opTable = OperatorTable.getInstance();
        FunctionRegistry funcReg = FunctionRegistry.getInstance();

        for (String token : rpn) {
            if (isNumber(token)) {
                stack.push(Double.parseDouble(token));
            } else if (opTable.isOperator(token)) {
                if (stack.size() < 2) throw new SyntaxErrorException("Invalid expression");
                double b = stack.pop();
                double a = stack.pop();
                if ("/".equals(token) && b == 0) throw new DivideByZeroException("Division by zero");
                stack.push(opTable.get(token).apply(a, b));
            } else if (funcReg.isFunction(token)) {
                if (stack.isEmpty()) throw new SyntaxErrorException("Invalid function call");
                double arg = stack.pop();
                stack.push(funcReg.get(token).apply(arg));
            } else {
                // Variable
                if (!variables.containsKey(token)) throw new UnknownVariableException("Unknown variable: " + token);
                stack.push(variables.get(token));
            }
        }
        if (stack.size() != 1) throw new SyntaxErrorException("Invalid expression");
        return stack.pop();
    }
}