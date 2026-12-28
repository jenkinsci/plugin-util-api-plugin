package io.jenkins.plugins.util;

import hudson.model.Run;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Navigates from the current results to the same results of any other build of the same job.
 *
 * @author Ullrich Hafner
 */
public class BuildResultNavigator {
    private static final String SLASH = "/";

    /**
     * Navigates from the current results to the same results of any other build of the same job.
     *
     * @param currentBuild
     *         the current build that owns the view results
     * @param currentAbsoluteBrowserUrl
     *         the absolute URL to the view results
     * @param resultId
     *         the ID of the static analysis results
     * @param selectedBuildDisplayName
     *         the selected build to open the new results for
     *
     * @return the URL to the results if possible
     */
    public Optional<String> getSameUrlForOtherBuild(
            final Run<?, ?> currentBuild,
            final String currentAbsoluteBrowserUrl,
            final String resultId,
            final String selectedBuildDisplayName) {
        for (Run<?, ?> run = currentBuild.getParent().getLastBuild(); run != null; run = run.getPreviousBuild()) {
            if (selectedBuildDisplayName.equals(run.getDisplayName())) {
                return getSameUrlForOtherBuild(currentBuild, currentAbsoluteBrowserUrl, resultId, run);
            }
        }
        return Optional.empty();
    }

    /**
     * Navigates from the current results to the same results of any other build of the same job.
     *
     * @param currentBuild
     *         the current build that owns the view results
     * @param viewUrl
     *         the absolute URL of the results. The job URL must be followed immediately by the current build
     *         number or a permalink, then the result ID. The prefix before the job is preserved, including
     *         folders and views. The query string and fragment are ignored.
     * @param resultId
     *         the ID of the static analysis results
     * @param selectedBuild
     *         the selected build to open the new results for
     *
     * @return the URL to the results if possible
     */
    public Optional<String> getSameUrlForOtherBuild(
            final Run<?, ?> currentBuild, final String viewUrl, final String resultId, final Run<?, ?> selectedBuild) {
        var job = currentBuild.getParent();
        var path = viewUrl.split("[?#]", 2)[0];
        // The context path may contain the same job name. Preserve any folder views before the job.
        var jobPath = SLASH + job.getShortUrl();
        var resultPattern = Pattern.compile("([^/]+)/" + Pattern.quote(resultId) + "(?:/|$)");
        for (int jobStart = path.lastIndexOf(jobPath);
                jobStart >= 0;
                jobStart = path.lastIndexOf(jobPath, jobStart - 1)) {
            int buildStart = jobStart + jobPath.length();
            var result = resultPattern.matcher(path).region(buildStart, path.length());
            if (result.lookingAt()) {
                var build = result.group(1);
                if (build.equals(String.valueOf(currentBuild.getNumber()))
                        || job.getPermalinks().get(build) != null) {
                    return Optional.of(path.substring(0, buildStart) + selectedBuild.getNumber() + SLASH + resultId);
                }
            }
        }
        return Optional.empty();
    }
}
