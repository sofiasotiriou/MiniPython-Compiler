import java.util.*;
import minipython.analysis.DepthFirstAdapter;
import minipython.node.*;

public class firstVisitor extends DepthFirstAdapter {

	private final HashMap<String, Node> variables;
	private final HashMap<String, Node> functions;
	private final HashMap<Node, VAR_TYPES> variableTypes;
	
	private final List<function> functionList;

	public static enum ERROR_TYPES {
		UNDECLARED_VARIABLE,
		UNDEFINED_FUNCTION,
		UNORDERED_PARAMS,
		WRONG_PARAMS,
		TYPE_MISMATCH,
		NONE_OPERATION,
		IDENTICAL_FUNCTIONS,
	}

	public static enum VAR_TYPES {
		INTEGER,
		DOUBLE,
		STRING,
		NONE,
		UNKNOWN,
	}

	public firstVisitor(HashMap<String, Node> variables, HashMap<String, Node> functions, 
			HashMap<Node, VAR_TYPES> variableTypes) {
		this.variables = variables;
		this.functions = functions;
		this.variableTypes = variableTypes;
		this.functionList = new ArrayList<>();
	}

	@Override
	public void outAGoal(AGoal node) {
		for (function function : functionList) {
			for (function f : functionList) {
				if (function != f && function.getName().equals(f.getName())) {
					if (function.getTotalParams() == f.getTotalParams() || function.getParams() == f.getParams()) {
						printError(node, ERROR_TYPES.IDENTICAL_FUNCTIONS, function.getName());
					}
				}
			}
		}
	}

	@Override
	public void inAIdentifier(AIdentifier node) {
		String name = node.getId().getText();
		Node parent = node.parent();

		if (parent instanceof AIdentifierArithmetics) {
			if (!variables.containsKey(name)) {
				printError(node, ERROR_TYPES.UNDECLARED_VARIABLE);
			}

		} else if (parent instanceof AForStatement forLoop) {

			AIdentifier id2 = (AIdentifier) forLoop.getId2();
			if (name.equals(id2.getId().getText()) && !variables.containsKey(name)) {
				printError(node, ERROR_TYPES.UNDECLARED_VARIABLE);
			}
		}
	}

	@Override
	public void outAIdentifier(AIdentifier node) {
		String name = node.getId().getText();
		Node parent = node.parent();

		if (parent instanceof AAssignmentStatement
			|| parent instanceof AExtraassignments
			|| parent instanceof AArgument) {
			variables.put(name, node);
			variableTypes.put(node, VAR_TYPES.UNKNOWN);

		} else if (parent instanceof AFunction) {
			functions.put(name, node);

		} else if (parent instanceof AForStatement forLoop) {
			AIdentifier id1 = (AIdentifier) forLoop.getId1();
			if (name.equals(id1.getId().getText())) {
				variables.put(name, node);
			}
		}
	}

	
	@Override
	@SuppressWarnings("unchecked")
	public void inAFunction(AFunction node) {
		String name = ((AIdentifier) node.getIdentifier()).getId().getText();
		function func = new function(name);

		// Get the function's parameter count
		LinkedList<AArgument> arguments = node.getArgument();
		
		if (!arguments.isEmpty()) {
			// CASE 1: Function has parameters
			AArgument firstArg = arguments.get(0);
			if (firstArg != null) {
				// Check if first parameter has default value
				LinkedList<AAssignval> assignvals = firstArg.getAssignval();
				if (assignvals != null && !assignvals.isEmpty()) {
					func.setDefaultParams(1);
				} else {
					func.setParams(1);
				}

				// Check extra parameters
				LinkedList<AExtraassignments> extraAssignments = firstArg.getExtraassignments();
				if (extraAssignments != null) {
					for (AExtraassignments extra : extraAssignments) {
						LinkedList<AAssignval> value = extra.getAssignval();
						if (value != null && !value.isEmpty()) {
							func.setDefaultParams(func.getDefaultParams() + 1);
						} else {
							func.setParams(func.getParams() + 1);
						}
					}
				}
			}
		} else {
			// CASE 2: Function has no parameters
			func.setParams(0);
			func.setDefaultParams(0);
		}
		
		functionList.add(func);
	}

	@Override
	public void outAFunction(AFunction node) {
		if (node.getStatement() instanceof AReturnStatement aReturnStatement) {
			PArithmetics arithmetics = aReturnStatement.getArithmetics();
			variableTypes.put(node.getIdentifier(), variableTypes.get(arithmetics));

		} else {  
			variableTypes.put(node.getIdentifier(), VAR_TYPES.NONE);
		}
	}

	@Override
	public void outAAssignmentStatement(AAssignmentStatement node) {
		String name = ((AIdentifier) node.getIdentifier()).getId().getText();
		String varName;
		List<Node> toRemove = new ArrayList<>();
		for (Node variable  : variableTypes.keySet()) {
			if (variable instanceof AIdentifier aIdentifier) {
				varName = aIdentifier.getId().getText();
				if (varName.equals(name)) {
					toRemove.add(variable);
					break;
				}
			}
		}
		for (Node n : toRemove) {
			variableTypes.remove(n);
		}

		PArithmetics arithmetics = node.getArithmetics();
		Class<? extends Node> arithmeticsClass = arithmetics.getClass();
		variableTypes.put(node.getIdentifier(), variableTypes.get(arithmeticsClass.cast(arithmetics)));
	}

	@Override
	public void outANumberArithmetics(ANumberArithmetics node) {
		variableTypes.put(node, getNumberSubtype(node.getNumber()));
	}

	@Override
	public void outAStrlitArithmetics(AStrlitArithmetics node) {
		variableTypes.put(node, VAR_TYPES.STRING);
	}

	@Override
	public void outANoneArithmetics(ANoneArithmetics node) {
		variableTypes.put(node, VAR_TYPES.NONE);
	}

	@Override
	public void outALenArithmetics(ALenArithmetics node) {
		variableTypes.put(node, VAR_TYPES.INTEGER);
	}

	
	@Override
	@SuppressWarnings(value = { "" })
	public void outAMaxminArithmetics(AMaxminArithmetics node) {
		Class<? extends Node> lClass = node.getArithmetics().getClass();
		Class<? extends LinkedList> rClass = node.getExtraarithmetics().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getArithmetics()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getExtraarithmetics()));
		
		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (lType == rType) {
			variableTypes.put(node, lType);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outAIdentifierArithmetics(AIdentifierArithmetics node) {
		String id = ((AIdentifier) node.getIdentifier()).getId().getText().trim();

		for (Node n : variableTypes.keySet()) {
			if (n instanceof AIdentifier aIdentifier) {
				if (id.equals(aIdentifier.getId().getText().trim())) {
					variableTypes.put(node, variableTypes.get(n));
					break;
				}
			}
		}
	}

	@Override
	public void outAPowArithmetics(APowArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (lType == VAR_TYPES.INTEGER && rType == VAR_TYPES.INTEGER) {
			variableTypes.put(node, VAR_TYPES.INTEGER);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node.getR(), ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outAPlusArithmetics(APlusArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (lType == rType) {
			variableTypes.put(node, lType);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outAMinusArithmetics(AMinusArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (lType == VAR_TYPES.INTEGER && rType == VAR_TYPES.INTEGER) {
			variableTypes.put(node, VAR_TYPES.INTEGER);
		} else if (lType == VAR_TYPES.STRING || rType == VAR_TYPES.STRING) {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		} else if (firstVisitor.isNumber(lType) && firstVisitor.isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outAMultArithmetics(AMultArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (lType == VAR_TYPES.INTEGER && rType == VAR_TYPES.INTEGER) {
			variableTypes.put(node, VAR_TYPES.INTEGER);
		} else if (lType == VAR_TYPES.INTEGER && rType == VAR_TYPES.STRING
				|| lType == VAR_TYPES.STRING && rType == VAR_TYPES.INTEGER) {
			variableTypes.put(node, VAR_TYPES.STRING);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outADivArithmetics(ADivArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	
	@Override
	public void outAModArithmetics(AModArithmetics node) {
		Class<? extends Node> lClass = node.getL().getClass();
		Class<? extends Node> rClass = node.getR().getClass();
		VAR_TYPES lType = variableTypes.get(lClass.cast(node.getL()));
		VAR_TYPES rType = variableTypes.get(rClass.cast(node.getR()));

		if (node.getL() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			lType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (node.getR() instanceof AIdentifierArithmetics aIdentifierArithmetics) {
			rType = findVariableType(((AIdentifier) aIdentifierArithmetics.getIdentifier()).getId().getText());
		}

		if (rType == VAR_TYPES.NONE || lType == VAR_TYPES.NONE) {
			printError(node, ERROR_TYPES.NONE_OPERATION);
		} else if (lType == VAR_TYPES.UNKNOWN || rType == VAR_TYPES.UNKNOWN) {
			variableTypes.put(node, VAR_TYPES.UNKNOWN);
		} else if (isNumber(lType) && isNumber(rType)) {
			variableTypes.put(node, VAR_TYPES.DOUBLE);
		} else {
			printError(node, ERROR_TYPES.TYPE_MISMATCH);
		}
	}

	@Override
	public void outAFunctionArithmetics(AFunctionArithmetics node) {
		String id = ((AIdentifier) ((AFunctionCall) node.getFunctionCall()).getIdentifier()).getId().getText();
		VAR_TYPES type = findVariableType(id);
		variableTypes.put(node, type);
	}


	// Helper methods
	public static void printError(Node node, ERROR_TYPES type) {
		String message = "Error";
		AIdentifier id;
		switch (type) {
			case UNDECLARED_VARIABLE -> {
                            id = (AIdentifier) node;
                            message += ": Undeclared variable named \'" + id.getId().getText() + "\'.";
                }

			case UNDEFINED_FUNCTION -> {
                            id = (AIdentifier) node;
                            message += ": Undefined function named \'" + id.getId().getText() + "\'.";
                }

			case UNORDERED_PARAMS -> {
                            AFunction function = (AFunction) node;
                            id = (AIdentifier) function.getIdentifier();
                            message += ": Parameter after default parameter in function \'" + id.getId().getText() + "\'.";
                }

			case WRONG_PARAMS -> {
                            id = (AIdentifier) ((AFunctionCall) node).getIdentifier();
                            message += ": Wrong parameters given for function named \'" + id.getId().getText() + "\'.";
                }

			case TYPE_MISMATCH -> message += ": Variable type mismatch";

			case NONE_OPERATION -> message += ": Illegal operation with None.";

			case IDENTICAL_FUNCTIONS -> {
                }

			default -> message += ": Unknown error.";
		}

		if (!(node instanceof AGoal)) {
			System.out.println(message);
			System.exit(-1);
		}
	}

	
	public static void printError(Node node, ERROR_TYPES type, String name) {
		String message = "Error";
		switch (type) {
			case IDENTICAL_FUNCTIONS -> message += ": Function \'" + name + "\' already defined with same parameter number.";

			default -> message += ": Unknown error.";
		}

		System.err.println(message);
		System.exit(-1);
	}

	private VAR_TYPES findVariableType(String token) {
		for (Node node : variableTypes.keySet()) {
			if (node instanceof AIdentifier aIdentifier) {
				if (token.trim().equals(aIdentifier.getId().getText().trim())) {
					return variableTypes.get(node);
				}
			}
		}

		return null;
	}

	
	public static VAR_TYPES getNumberSubtype(PNumber number) {
		if (number instanceof AIntNumber) {
			return VAR_TYPES.INTEGER;
		} else {
			return VAR_TYPES.DOUBLE;
		}
	}

	
	public static boolean isNumber(VAR_TYPES type) {
		return type == VAR_TYPES.INTEGER || type == VAR_TYPES.DOUBLE;
	}


	public HashMap<String, Node> getVariables() {
		return variables;
	}

	public HashMap<String, Node> getFunctions() {
		return functions;
	}

	public HashMap<Node, VAR_TYPES> getVariableTypes() {
		return variableTypes;
	}

	public List<function> getFunctionList() {
		return functionList;
	}
}
