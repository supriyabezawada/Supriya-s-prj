package SCWEP;
import java.io.*;
import java.util.*;
import java.util.regex.*;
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
// Custom Exceptions
class SyntaxErrorException extends Exception {
    public SyntaxErrorException(String msg) { super(msg); }
}
class DivideByZeroException extends Exception {
    public DivideByZeroException(String msg) { super(msg); }
}
class UnknownVariableException extends Exception {
    public UnknownVariableException(String msg) { super(msg); }
}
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
// FunctionRegistry (Singleton, Factory)
class FunctionRegistry {
    private static FunctionRegistry instance;
    private Map<String, Function> functions = new HashMap<>();
    private FunctionRegistry() {
        // Defaults; more loaded from functions.cfg
        functions.put("sin", args -> Math.sin(args[0]));
        functions.put("cos", args -> Math.cos(args[0]));
        functions.put("tan", args -> Math.tan(args[0]));
        functions.put("sqrt", args -> Math.sqrt(args[0]));
        functions.put("log", args -> Math.log(args[0]));
    }
    public static FunctionRegistry getInstance() {
        if (instance == null) instance = new FunctionRegistry();
        return instance;
    }
    public void loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("=");
                if (parts.length == 2) {
                    // Assume format: name=fully.qualified.ClassName
                    // For simplicity, hardcode known ones; extend with reflection if needed
                    functions.put(parts[0], getFunctionFromClass(parts[1]));
                }
            }
        } catch (IOException e) {
        	System.err.println("Error exporting: " + e.getMessage());
        }
    }
    private Function getFunctionFromClass(String className) {
        // Simplified; in real impl, use reflection
        switch (className) {
            case "java.lang.Math.sin": return args -> Math.sin(args[0]);
            default: return args -> 0; // Placeholder
        }
    }
    public Function get(String name) { return functions.get(name); }
    public boolean isFunction(String token) { return functions.containsKey(token); }
}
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
// Main Calculator Class
public class Calc {
    private Map<String, Double> variables = new HashMap<>();
    private List<String> history = new ArrayList<>();
    private static final String HISTORY_FILE = "calc_history.txt";
    private static final String ERROR_LOG = "errors.log";
    public Calc() {
        loadVariables();
        FunctionRegistry.getInstance().loadFromFile("functions.cfg");
    }
    private void loadVariables() {
        try (BufferedReader br = new BufferedReader(new FileReader("vars.cfg"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("=");
                if (parts.length == 2) {
                    variables.put(parts[0], Double.parseDouble(parts[1]));
                }
            }
        } catch (IOException e) {
            logError("Error loading vars.cfg: " + e.getMessage());
        }
    }
    private void logError(String msg) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(ERROR_LOG, true))) {
            pw.println(new Date() + ": " + msg);
        } catch (IOException e) {
            System.err.println("Failed to log error: " + e.getMessage());
        }
    }
    private void appendHistory(String entry) {
        history.add(entry);
        try (PrintWriter pw = new PrintWriter(new FileWriter(HISTORY_FILE, true))) {
            pw.println(entry);
        } catch (IOException e) {
            logError("Error appending history: " + e.getMessage());
        }
    }
    private void exportHistory() {
        // Snapshot of last session (simplified: write all history)
        try (PrintWriter pw = new PrintWriter(new FileWriter(HISTORY_FILE + ".snapshot"))) {
            history.forEach(pw::println);
        } catch (IOException e) {
            logError("Error exporting: " + e.getMessage());
        }
    }
    public void run() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Scientific Calculator. Commands: set var=val, eval \"expr\", vars, history, export, quit");

        while (true) {
            System.out.print("> ");
            String input = scanner.nextLine().trim();
            if ("quit".equals(input)) break;

            try {
                if (input.startsWith("set ")) {
                    String[] parts = input.substring(4).split("=");
                    if (parts.length == 2) {
                        variables.put(parts[0], Double.parseDouble(parts[1]));
                        System.out.println("Set " + parts[0] + " = " + parts[1]);
                    }
                } else if (input.startsWith("eval ")) {
                    String expr = input.substring(5).replaceAll("\"", "");
                    List<String> tokens = ExpressionParser.tokenize(expr);
                    List<String> rpn = ExpressionParser.toRPN(tokens);
                    double result = ExpressionParser.evaluateRPN(rpn, variables);
                    String entry = expr + " = " + result;
                    appendHistory(entry);
                    System.out.println(entry);
                } else if ("vars".equals(input)) {
                    variables.forEach((k, v) -> System.out.println(k + " = " + v));
                } else if ("history".equals(input)) {
                    history.stream().forEach(System.out::println);
                } else if ("export".equals(input)) {
                    exportHistory();
                    System.out.println("History exported.");
                } else {
                    System.out.println("Unknown command.");
                }
            } catch (Exception e) {
                logError(e.getMessage());
                System.out.println("Error: " + e.getMessage());
            }
        }
     scanner.close();
    }
    public static void main(String[] args) {
        new Calc().run();
   }
}