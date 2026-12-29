package io.jenkins.plugins.util;

import edu.hm.hafner.util.FilteredLog;
import edu.hm.hafner.util.VisibleForTesting;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Evaluates a given set of quality gates.
 *
 * @param <T>
 *         the concrete type of the quality gates
 *
 * @author Johannes Walter
 */
public abstract class QualityGateEvaluator<T extends QualityGate> {
    private final List<T> qualityGates = new ArrayList<>();

    @VisibleForTesting
    QualityGateEvaluator() {
        this(List.of());
    }

    /**
     * Creates a new quality evaluator for the specified quality gates.
     *
     * @param qualityGates
     *         the quality gates to evaluate
     */
    protected QualityGateEvaluator(final Collection<? extends T> qualityGates) {
        this.qualityGates.addAll(qualityGates);
    }

    /**
     * Enforces the quality gates for the specified run.
     *
     * @param resultHandler
     *         the result handler to publish the result
     * @param log
     *         the logger
     *
     * @return result of the evaluation, expressed by a build state
     */
    public QualityGateResult evaluate(final ResultHandler resultHandler, final FilteredLog log) {
        var result = createResult();

        if (qualityGates.isEmpty()) {
            log.logInfo("No quality gates have been set - skipping");
        } else {
            log.logInfo("Evaluating quality gates");
            for (T qualityGate : qualityGates) {
                evaluate(qualityGate, result);
            }

            if (result.isSuccessful()) {
                log.logInfo("-> All quality gates have been passed");
            } else {
                var message = "-> Some quality gates have been missed: overall result is %s"
                        .formatted(result.getOverallStatus().getResult());
                log.logInfo(message);
                // A stage-only error must not mask a warning that also affects the build.
                publishResult(resultHandler, result, message);
            }
            log.logInfo("-> Details for each quality gate:");
            result.getMessages().forEach(message -> log.logInfo("   - " + message));
        }

        return result;
    }

    private static void publishResult(
            final ResultHandler handler, final QualityGateResult result, final String message) {
        boolean hasWarning =
                result.getResultItems().stream().anyMatch(item -> item.getStatus() == QualityGateStatus.WARNING);
        if (result.getOverallStatus() == QualityGateStatus.ERROR && hasWarning) {
            handler.publishResult(
                    QualityGateStatus.WARNING,
                    "-> A quality gate was missed: build result is %s"
                            .formatted(QualityGateStatus.WARNING.getResult()));
        }
        handler.publishResult(result.getOverallStatus(), message);
    }

    @VisibleForTesting
    QualityGateResult createResult() {
        return new QualityGateResult();
    }

    protected abstract void evaluate(T qualityGate, QualityGateResult result);

    /**
     * Appends all the specified quality gates to the end of the existing quality gates.
     *
     * @param additionalQualityGates
     *         the quality gates to add
     */
    public void addAll(final Collection<? extends T> additionalQualityGates) {
        this.qualityGates.addAll(additionalQualityGates);
    }

    /**
     * Returns whether at least one quality gate has been added.
     *
     * @return {@code true} if at least one quality gate has been added, {@code false} otherwise
     */
    public boolean isEnabled() {
        return !qualityGates.isEmpty();
    }
}
