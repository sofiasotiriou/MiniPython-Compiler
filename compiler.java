import java.io.*;
import java.util.*;
import minipython.lexer.Lexer;
import minipython.lexer.LexerException;
import minipython.node.*;
import minipython.parser.Parser;
import minipython.parser.ParserException;

public class compiler {
    public static void main(String[] args) {
        try {
            Parser parser =
                new Parser(
                new Lexer(
                new PushbackReader(
                new FileReader(args[0]), 1024)));

            HashMap<String, Node> variables =  new HashMap<>();
            HashMap<String, Node> functions =  new HashMap<>();
            HashMap<Node, firstVisitor.VAR_TYPES> variableTypes = new HashMap<>();

            Start ast = parser.parse();

            firstVisitor firstVisitor = new firstVisitor(variables, functions, variableTypes);
            ast.apply(firstVisitor);
            secondVisitor secondVisitor = new secondVisitor(firstVisitor.getVariables(), firstVisitor.getFunctions(), firstVisitor.getVariableTypes());
            ast.apply(secondVisitor);

        } catch (IOException | LexerException | ParserException e) {
            System.err.println(e);
        }
    }
}