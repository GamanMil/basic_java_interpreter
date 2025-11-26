grammar SimpleLang;

prog : dec+ EOF;

dec
    : type Idfr LParen vardec? RParen body
    ;

vardec
    : type Idfr (Comma type Idfr)*
    ;

body
    : LBrace (type Idfr Assign exp Semicolon)* ene RBrace
    ;

block
    : LBrace ene RBrace
    ;

ene
    : exp (Semicolon exp)*
    ;

exp
    : Idfr                                      # IdExpr
    | IntLit                                    # IntExpr
    | BoolLit                                   # BoolExpr
    | Idfr Assign exp                           # AssignExpr
    | LParen exp binop exp RParen               # BinOpExpr
    | unop exp                                  # UnOpExpr
    | Idfr LParen args? RParen                  # InvokeExpr
    | block                                     # BlockExpr
    | If exp Then block Else block              # IfExpr
    | While exp Do block                        # WhileExpr
    | Repeat block Until exp                    # RepeatExpr
    | Print exp                                 # PrintExpr
    | Space                                     # SpaceExpr
    | Newline                                   # NewlineExpr
    | Skip                                      # SkipExpr
    ;

args
    : exp (Comma exp)*
    ;

binop
    : Eq | Less | Greater | LessEq | GreaterEq
    | Plus | Minus | Times | Div
    | BitAnd | BitOr | BitXor
    ;

unop
    : Minus | BitNot
    ;

type
    : IntType | BoolType | UnitType
    ;

If      : 'if' ;
Then    : 'then' ;
Else    : 'else' ;
While   : 'while' ;
Do      : 'do' ;
Repeat  : 'repeat' ;
Until   : 'until' ;
Print   : 'print' ;
Space   : 'space' ;
Newline : 'newline' ;
Skip    : 'skip' ;

IntType  : 'int' ;
BoolType : 'bool' ;
UnitType : 'unit' ;

BoolLit : 'true' | 'false' ;

LParen    : '(' ;
RParen    : ')' ;
LBrace    : '{' ;
RBrace    : '}' ;
Semicolon : ';' ;
Comma     : ',' ;

Assign    : ':=' ;
Eq        : '==' ;
Less      : '<' ;
Greater   : '>' ;
LessEq    : '<=' ;
GreaterEq : '>=' ;

Plus      : '+' ;
Minus     : '-' ;
Times     : '*' ;
Div       : '/' ;

BitAnd    : '&' ;
BitOr     : '|' ;
BitXor    : '^' ;
BitNot    : '~' ;

IntLit
    : '0'
    | [1-9] [0-9]* ;

Idfr
    : [a-z] [a-zA-Z0-9_]*
    ;

WS : [ \n\r\t]+ -> skip ;