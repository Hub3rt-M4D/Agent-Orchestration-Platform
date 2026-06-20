package com.flabs.execution_service.runtime.executor;

import java.util.List;
import java.util.Map;

import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

@Component
public class SpelTransformationExecutor implements TransformationExecutor {

    private static final ExpressionParser PARSER = new SpelExpressionParser();

    @Override
    public TransformationResult execute(TransformationRequest request) {
        long start = System.currentTimeMillis();
        try {
            Object output = transform(request);
            return new TransformationResult(true, output, null,
                    System.currentTimeMillis() - start, List.of());
        } catch (Exception e) {
            return new TransformationResult(false, null, e.getMessage(),
                    System.currentTimeMillis() - start, List.of());
        }
    }

    private Object transform(TransformationRequest request) {
        String type = request.transformationType() == null ? "SPEL" : request.transformationType().toUpperCase();
        return switch (type) {
            case "PASS_THROUGH" -> request.inputs().values().stream().findFirst().orElse(null);
            case "TEMPLATE" -> fillTemplate(request.expression(), request.inputs());
            default -> evaluateSpel(request.expression(), request.inputs());
        };
    }

    private Object evaluateSpel(String expression, Map<String, Object> inputs) {
        if (expression == null || expression.isBlank()) return inputs;
        StandardEvaluationContext ctx = new StandardEvaluationContext(inputs);
        ctx.setVariable("inputs", inputs);
        return PARSER.parseExpression(expression).getValue(ctx);
    }

    // Replaces ${key} placeholders in the template with values from inputs.
    private String fillTemplate(String template, Map<String, Object> inputs) {
        if (template == null) return null;
        String result = template;
        for (var entry : inputs.entrySet()) {
            result = result.replace("${" + entry.getKey() + "}",
                    entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
        }
        return result;
    }
}
