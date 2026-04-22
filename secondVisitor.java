import java.util.*;
import minipython.analysis.DepthFirstAdapter;
import minipython.node.*;


public class secondVisitor extends DepthFirstAdapter {
    private final HashMap<String, Node> variables;
    private final HashMap<String, Node> functions;
    private final HashMap<Node, firstVisitor.VAR_TYPES> variableTypes;

    public secondVisitor(HashMap<String, Node> variables, HashMap<String, Node> functions, 
            HashMap<Node, firstVisitor.VAR_TYPES> variableTypes) {
		this.variables = variables;
		this.functions = functions;
        this.variableTypes = variableTypes;
	}

    @Override
    @SuppressWarnings("unchecked")
    public void outAFunctionCall(AFunctionCall node) {
        // Function name
        AIdentifier identifier = (AIdentifier) node.getIdentifier();
        String name = identifier.getId().getText();

        // Ensure function definition
        if (!functions.containsKey(name)) {
            firstVisitor.printError(identifier, firstVisitor.ERROR_TYPES.UNDEFINED_FUNCTION);
            return;
        }

        // Retrieve arguments from function definition
        AFunction function = (AFunction) (functions.get(name).parent());
        LinkedList<AArgument> arguments = function.getArgument();
        List<String> expectedArguments = new ArrayList<>();


        // Cast first argument into AIdentifier and retrieve the token name
        int defaultIndex = 0;
        if (!arguments.isEmpty()) {
            expectedArguments.add(((AIdentifier) arguments.get(0).getIdentifier()).getId().getText());
            if (!arguments.get(0).getAssignval().isEmpty()) {
                defaultIndex = 1;
            }

            for (AExtraassignments argument : ((LinkedList<AExtraassignments>) arguments.get(0).getExtraassignments())) {
                expectedArguments.add(((AIdentifier) argument.getIdentifier()).getId().getText());

                // Check for default parameters
                LinkedList<AAssignval> value = argument.getAssignval();
                if (!value.isEmpty() && defaultIndex == 0) {
                    defaultIndex = expectedArguments.size();

                } else if (value.isEmpty() && defaultIndex > 0) {
                    firstVisitor.printError(function, firstVisitor.ERROR_TYPES.UNORDERED_PARAMS);
                }
            }
        }

        // Get arguments from call statement
        LinkedList<AArgList> argumentsCall = node.getArgList();
        List<PArithmetics> givenArguments = new ArrayList<>();

        // Cast and get the arguments' values from call statement
        if (!argumentsCall.isEmpty()) {
            givenArguments.add(argumentsCall.get(0).getArithmetics());
            for (AExtraarithmetics argument : (LinkedList<AExtraarithmetics>) argumentsCall.get(0).getExtraarithmetics()) {
                givenArguments.add(argument.getArithmetics());
            }
        }

        // Compare arguments from definition with the ones from the call
        if (givenArguments.size() < defaultIndex - 1 || givenArguments.size() > expectedArguments.size()) {
            firstVisitor.printError(node, firstVisitor.ERROR_TYPES.WRONG_PARAMS);
        }

        // Check that correct number of parameters has been given
        firstVisitor.VAR_TYPES type;
        if (!argumentsCall.isEmpty()) {
            LinkedList<AExtraassignments> params = arguments.get(0).getExtraassignments();
            LinkedList<AExtraarithmetics> args = argumentsCall.get(0).getExtraarithmetics();
            for (int i = 0; i < expectedArguments.size(); i++) {
                if (i < givenArguments.size()) {
                    // Get argument's type from function's call
                    if (i == 0) {
                        type = variableTypes.get(givenArguments.get(i));
                        variableTypes.put(arguments.get(0).getIdentifier(), type);
                    } else {
                        type = variableTypes.get(args.get(i - 1).getArithmetics());
                        variableTypes.put(params.get(i - 1).getIdentifier(), type);
                    }

                } else {  // Default values included
                    // Use default value to set variable's type
                    AExtraassignments value = params.get(i - 1);
                    type = variableTypes.get(((LinkedList<AAssignval>) value.getAssignval()).get(0).getArithmetics());
                    variableTypes.put(params.get(i - 1).getIdentifier(), type);
                }
            }
        } else if (!arguments.isEmpty()) {  // Only default parameters present
            LinkedList<AAssignval> firstValue = arguments.get(0).getAssignval();
            if (!firstValue.isEmpty()) {
                type = variableTypes.get(firstValue.get(0).getArithmetics());
                variableTypes.put(arguments.get(0).getIdentifier(), type);
            }

            LinkedList<AAssignval> value;
            for (AExtraassignments param : (LinkedList<AExtraassignments>) arguments.get(0).getExtraassignments()) {
                value = param.getAssignval();
                type = variableTypes.get(value.get(0).getArithmetics());
                variableTypes.put(param.getIdentifier(), type);
            }
        }

        if (function.getStatement() != null) {
            function.getStatement().apply(this);
        }
    }

    @Override
    public void outAFunctionArithmetics(AFunctionArithmetics node) {
        String funcName = ((AIdentifier) ((AFunctionCall) node.getFunctionCall()).getIdentifier()).getId().getText();
        
        if (!functions.containsKey(funcName)) {
            firstVisitor.printError(node, firstVisitor.ERROR_TYPES.UNDEFINED_FUNCTION);
        }
    }



    // Helper methods - Getters 
    public HashMap<String, Node> getVariables() {
        return variables;
    }

    public HashMap<String, Node> getFunctions() {
        return functions;
    }

    public HashMap<Node, firstVisitor.VAR_TYPES> getVariableTypes() {
        return variableTypes;
    }
}