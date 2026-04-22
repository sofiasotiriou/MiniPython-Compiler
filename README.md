# MiniPython Compiler
A compiler for a subset of the Python language done using SableCC and Java.

## Overview and Structure 
The project follows a semantic analysis approach based on a two-pass traversal of the Abstract Syntax Tree (AST) with the Visitor pattern.

The compiler catches 7 types of errors throughout the two traversals of the AST: 

- Undeclared variable use 
- Undefined function use 
- Wrong order of parameters in a function (default parameters before non-default parameters)
- Wrong parameters during a function call 
- Type mismatch 
- Computations using the NONE constant 
- Identical function declaration

It is noted that there were no case methods implemented in the two visitors, instead opting for out (and in a few cases in) methods. This structure was chosed because the order of the traversal on the nodes did not need to be changed, only enhanced with specific actions. 

The files included are: 

- *compiler.java*: acts as the main driver (similar to a ParserTest). It verifies the correctness of the implementation of the two visitors.
It also initializes the symbol tables: a HashMap for variables, one for functions and one for function types.
It then traverses the AST and invokes both visitors.

- *firstVisitor.java*: implements the first traversal of the AST. The symbol tables are filled and basic type and validity checks are conducted.

- *secondVisitor.java*: implements the second traversal of the AST to check the (now-filled) symbol tables for undefined functions or inconsistencies concerning the parameters of a function (wrong or unordered parameters).

- *function.java*: a helper class to facilitate the checks concerning functions. 


## Compilation instructions 
To compile correctly, 'sableCC' needs to be installed. In the project directory, add 'sablecc.bat' and 'lib/sablecc.jar'. 

Run the following commands: 
1. 'sablecc gram.grammar'
2. 'javac compiler.java'
3. 'java compiler example.py'

## Sample tests and results 
 Below are provided the results of the runthrough of the tests (where each test corresponds to one of 7 errors detectable) provided in the *example.py* file.

 <img src="https://github.com/user-attachments/assets/cd7f5b98-81b7-42af-96fa-a9f628144669">
