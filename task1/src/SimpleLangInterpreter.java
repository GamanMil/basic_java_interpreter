import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.*;

public class SimpleLangInterpreter extends AbstractParseTreeVisitor<Integer> implements SimpleLangVisitor<Integer> {

    private final Map<String, SimpleLangParser.DecContext> global_funcs = new HashMap<>();
    private final Stack<Map<String, Integer>> frames = new Stack<>();

    public Integer visitProgram(SimpleLangParser.ProgContext ctx, String[] args) {
        for (SimpleLangParser.DecContext dec : ctx.dec()) {
            String funcName = dec.Idfr().getText();
            global_funcs.put(funcName, dec);
        }

        SimpleLangParser.DecContext main = global_funcs.get("main");
        if (main == null) {
            throw new RuntimeException("No main function found.");
        }

        Map<String, Integer> newFrame = new HashMap<>();

        if (main.vardec() != null) {
            List<TerminalNode> params = main.vardec().Idfr();
            if (args.length != params.size()) {
                throw new RuntimeException("Argument count mismatch for main.");
            }

            for (int i = 0; i < params.size(); ++i) {
                String paramName = params.get(i).getText();
                String argVal = args[i];

                if (argVal.equals("true")) {
                    newFrame.put(paramName, 1);
                } else if (argVal.equals("false")) {
                    newFrame.put(paramName, 0);
                } else {
                    newFrame.put(paramName, Integer.parseInt(argVal));
                }
            }
        }

        frames.push(newFrame);
        Integer result = visit(main);
        return result;
    }

    @Override public Integer visitProg(SimpleLangParser.ProgContext ctx) {
        throw new RuntimeException("Use the overloaded visitProgram with args");
    }

    @Override
    public Integer visitDec(SimpleLangParser.DecContext ctx) {
        Integer returnValue = visit(ctx.body());
        frames.pop();
        return returnValue;
    }

    @Override
    public Integer visitBody(SimpleLangParser.BodyContext ctx) {
        for (int i = 0; i < ctx.Idfr().size(); i++) {
            String varName = ctx.Idfr(i).getText();
            Integer initValue = visit(ctx.exp(i));
            frames.peek().put(varName, initValue);
        }

        return visit(ctx.ene());
    }

    @Override
    public Integer visitEne(SimpleLangParser.EneContext ctx) {
        Integer returnValue = null;
        for (SimpleLangParser.ExpContext exp : ctx.exp()) {
            returnValue = visit(exp);
        }
        return returnValue;
    }

    @Override
    public Integer visitBlock(SimpleLangParser.BlockContext ctx) {
        return visit(ctx.ene());
    }

    @Override
    public Integer visitIntExpr(SimpleLangParser.IntExprContext ctx) {
        return Integer.parseInt(ctx.IntLit().getText());
    }

    @Override
    public Integer visitBoolExpr(SimpleLangParser.BoolExprContext ctx) {
        return ctx.BoolLit().getText().equals("true") ? 1 : 0;
    }

    @Override
    public Integer visitIdExpr(SimpleLangParser.IdExprContext ctx) {
        String id = ctx.Idfr().getText();
        if (!frames.peek().containsKey(id)) {
            throw new RuntimeException("Variable not defined: " + id);
        }
        return frames.peek().get(id);
    }

    @Override
    public Integer visitAssignExpr(SimpleLangParser.AssignExprContext ctx) {
        String id = ctx.Idfr().getText();
        Integer value = visit(ctx.exp());

        if (frames.peek().containsKey(id)) {
            frames.peek().put(id, value);
        } else {
            throw new RuntimeException("Cannot assign to undefined variable: " + id);
        }
        return value;
    }

    @Override
    public Integer visitBinOpExpr(SimpleLangParser.BinOpExprContext ctx) {
        Integer left = visit(ctx.exp(0));
        Integer right = visit(ctx.exp(1));
        int opType = ((TerminalNode) ctx.binop().getChild(0)).getSymbol().getType();

        switch (opType) {
            case SimpleLangParser.Plus:  return left + right;
            case SimpleLangParser.Minus: return left - right;
            case SimpleLangParser.Times: return left * right;
            case SimpleLangParser.Div:   return left / right;

            case SimpleLangParser.Eq:        return Objects.equals(left, right) ? 1 : 0;
            case SimpleLangParser.Less:      return (left < right) ? 1 : 0;
            case SimpleLangParser.Greater:   return (left > right) ? 1 : 0;
            case SimpleLangParser.LessEq:    return (left <= right) ? 1 : 0;
            case SimpleLangParser.GreaterEq: return (left >= right) ? 1 : 0;

            case SimpleLangParser.BitAnd: return left & right;
            case SimpleLangParser.BitOr:  return left | right;
            case SimpleLangParser.BitXor: return left ^ right;

            default: throw new RuntimeException("Unknown Binary Operator");
        }
    }

    @Override
    public Integer visitUnOpExpr(SimpleLangParser.UnOpExprContext ctx) {
        Integer val = visit(ctx.exp());
        int opType = ((TerminalNode) ctx.unop().getChild(0)).getSymbol().getType();

        if (opType == SimpleLangParser.Minus) {
            return -val;
        } else if (opType == SimpleLangParser.BitNot) {
            return (val == 0) ? 1 : 0;
        }
        return null;
    }

    @Override
    public Integer visitInvokeExpr(SimpleLangParser.InvokeExprContext ctx) {
        String funcName = ctx.Idfr().getText();
        SimpleLangParser.DecContext dec = global_funcs.get(funcName);
        if (dec == null) {
            throw new RuntimeException("Function not found: " + funcName);
        }

        List<Integer> argValues = new ArrayList<>();
        if (ctx.args() != null) {
            for (SimpleLangParser.ExpContext exp : ctx.args().exp()) {
                argValues.add(visit(exp));
            }
        }

        Map<String, Integer> newFrame = new HashMap<>();
        if (dec.vardec() != null) {
            List<TerminalNode> params = dec.vardec().Idfr();
            if (argValues.size() != params.size()) {
                throw new RuntimeException("Argument count mismatch for function: " + funcName);
            }
            for (int i = 0; i < params.size(); i++) {
                newFrame.put(params.get(i).getText(), argValues.get(i));
            }
        } else if (!argValues.isEmpty()) {
            throw new RuntimeException("Function " + funcName + " takes no arguments.");
        }

        frames.push(newFrame);
        return visit(dec);
    }

    @Override
    public Integer visitIfExpr(SimpleLangParser.IfExprContext ctx) {
        Integer cond = visit(ctx.exp());
        if (cond != 0) {
            return visit(ctx.block(0));
        } else {
            return visit(ctx.block(1));
        }
    }

    @Override
    public Integer visitWhileExpr(SimpleLangParser.WhileExprContext ctx) {
        Integer result = null;
        while (visit(ctx.exp()) != 0) {
            result = visit(ctx.block());
        }
        return result;
    }

    @Override
    public Integer visitRepeatExpr(SimpleLangParser.RepeatExprContext ctx) {
        Integer result;
        do {
            result = visit(ctx.block());
        }
        while (visit(ctx.exp()) == 0);

        return result;
    }

    @Override
    public Integer visitPrintExpr(SimpleLangParser.PrintExprContext ctx) {
        SimpleLangParser.ExpContext exp = ctx.exp();
        if (exp instanceof SimpleLangParser.NewlineExprContext ||
                exp instanceof SimpleLangParser.SpaceExprContext)
        {
            visit(exp);
        }
        else
        {
            Integer val = visit(exp);
            System.out.print(val);
        }
        return 0;
    }

    @Override
    public Integer visitSpaceExpr(SimpleLangParser.SpaceExprContext ctx) {
        System.out.print(" ");
        return 0;
    }

    @Override
    public Integer visitNewlineExpr(SimpleLangParser.NewlineExprContext ctx) {
        System.out.println();
        return 0;
    }

    @Override
    public Integer visitSkipExpr(SimpleLangParser.SkipExprContext ctx) {
        return 0;
    }

    @Override
    public Integer visitBlockExpr(SimpleLangParser.BlockExprContext ctx) {
        return visit(ctx.block());
    }

    @Override public Integer visitType(SimpleLangParser.TypeContext ctx) { return null; }
    @Override public Integer visitVardec(SimpleLangParser.VardecContext ctx) { return null; }
    @Override public Integer visitArgs(SimpleLangParser.ArgsContext ctx) { return null; }
    @Override public Integer visitBinop(SimpleLangParser.BinopContext ctx) { return null; }
    @Override public Integer visitUnop(SimpleLangParser.UnopContext ctx) { return null; }
}