package SCWEP;
import java.util.*;
import java.io.*;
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