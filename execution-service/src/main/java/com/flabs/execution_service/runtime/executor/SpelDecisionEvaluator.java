package com.flabs.execution_service.runtime.executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import com.flabs.execution_service.runtime.state.WorkflowStateContract;

@Component
public class SpelDecisionEvaluator implements DecisionEvaluator {

    private static final Logger log = LoggerFactory.getLogger(SpelDecisionEvaluator.class);
    private static final ExpressionParser PARSER = new SpelExpressionParser();

    @Override
    public DecisionResult evaluate(DecisionRequest request) {
        String expression = request.expression();
        if (expression == null || expression.isBlank()) {
            log.warn("Expresion de decision vacia o nula en nodo de decision");
            return new DecisionResult(false, null, null, "expression is blank");
        }
        try {
            WorkflowStateContract.refresh(request.state());
            StandardEvaluationContext ctx = new StandardEvaluationContext(request.state());
            ctx.setVariable("state", request.state());
            ctx.setVariable("input", request.state().get(WorkflowStateContract.INPUT));
            ctx.setVariable("inputs", request.state().get(WorkflowStateContract.INPUTS));
            ctx.setVariable("nodes", request.state().get(WorkflowStateContract.NODES));
            ctx.setVariable("workflow", request.state().get(WorkflowStateContract.WORKFLOW));
            ctx.setVariable("trigger", request.state().get(WorkflowStateContract.TRIGGER));
            Expression expr = PARSER.parseExpression(expression);
            Object value = expr.getValue(ctx);
            String route = toRoute(value);
            log.debug("Decision evaluada expression='{}' rawValue={} route='{}'", expression, value, route);
            return new DecisionResult(route != null, route, value, null);
        } catch (Exception e) {
            log.warn("Error al evaluar expresion SpEL expression='{}' error='{}'", expression, e.getMessage());
            return new DecisionResult(false, null, null, e.getMessage());
        }
    }

    private String toRoute(Object value) {
        if (value == null) return null;
        if (value instanceof Boolean b) return b ? "true" : "false";
        if (value instanceof String s) return s.isBlank() ? null : s;
        return String.valueOf(value);
    }
}
