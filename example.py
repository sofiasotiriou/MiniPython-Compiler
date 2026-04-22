"Test 1 - Unordered Parameters" 
k = 5
l = 1
def add(x=1, y): 
    return x + y
add(k,1)


"Test 2 - Type Mismatch"
def add(x, y): 
    return x + y
h = "hello world" + 2
add(k,5)


"Test 3 - Undefined Function"
def add(x, y, z): 
    return x + y + z 
add(1,2,3)
sub(1,2,3)


"Test 4 - Identical Functions"
def add(x, y): 
    print x
def add(x. y): 
    print y


"Test 5 - None Operation" 
x = 1
print x - None 


"Test 6 - Wrong Parameters" 
def add(x, y, z=2): 
    return x + y + z 
add(1)


"Test 7 - Undeclared Variable" 
def add(x, y): 
    return x + y 
k = 1
print n 
n = 0 