package io.jenkins.plugins.util;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import hudson.PermalinkList;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.PermalinkProjectAction.Permalink;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests the class {@link BuildResultNavigator}.
 *
 * @author Ullrich Hafner
 */
class BuildResultNavigatorTest {
    private static final String FOLDER_JOB = "https://ci.example.org/job/team/view/QA/job/project/";

    @Test
    void shouldNavigateFromAPermalinkInAFolderView() {
        assertThat(navigate(FOLDER_JOB + "lastSuccessfulBuild/coverage/details?tab=all#L12"))
                .contains(FOLDER_JOB + "111/coverage");
    }

    @Test
    void shouldNavigateFromABuildNumberInAFolderView() {
        assertThat(navigate(FOLDER_JOB + "100/coverage")).contains(FOLDER_JOB + "111/coverage");
    }

    @Test
    void shouldPreserveTheSameJobPathInTheContextPath() {
        var prefix = "https://ci.example.org/job/project/lastSuccessfulBuild/coverage/job/project/";
        assertThat(navigate(prefix + "100/coverage")).contains(prefix + "111/coverage");
    }

    @Test
    void shouldIgnoreJobPathInsideTheResult() {
        assertThat(navigate(FOLDER_JOB + "100/coverage/source/job/project/Example.java"))
                .contains(FOLDER_JOB + "111/coverage");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://ci.example.org/other/",
                FOLDER_JOB + "unknown/coverage",
                FOLDER_JOB + "lastSuccessfulBuild/coverage-extra"
            })
    void shouldRejectUnrelatedUrls(final String url) {
        assertThat(navigate(url)).isEmpty();
    }

    private Optional<String> navigate(final String url) {
        var navigator = new BuildResultNavigator();
        var job = mock(FreeStyleProject.class);
        var current = mock(FreeStyleBuild.class);
        var selected = mock(FreeStyleBuild.class);
        when(current.getParent()).thenReturn(job);
        when(current.getNumber()).thenReturn(100);
        when(job.getShortUrl()).thenReturn("job/project/");
        when(selected.getNumber()).thenReturn(111);
        var link = mock(Permalink.class);
        when(link.getId()).thenReturn("lastSuccessfulBuild");
        var links = new PermalinkList();
        links.add(link);
        when(job.getPermalinks()).thenReturn(links);

        return navigator.getSameUrlForOtherBuild(current, url, "coverage", selected);
    }

    @Test
    void shouldNavigateToSelectedBuild() {
        var navigator = new BuildResultNavigator();

        FreeStyleBuild current = mock(FreeStyleBuild.class);
        FreeStyleProject job = mock(FreeStyleProject.class);
        when(current.getParent()).thenReturn(job);
        when(current.getNumber()).thenReturn(100);

        FreeStyleBuild lastBuild = mock(FreeStyleBuild.class);
        when(job.getShortUrl()).thenReturn("job/pipeline-analysis-model/");
        when(job.getLastBuild()).thenReturn(lastBuild);
        when(lastBuild.getDisplayName()).thenReturn("last-build");
        when(lastBuild.getNumber()).thenReturn(111);

        assertThat(navigator.getSameUrlForOtherBuild(
                        current,
                        "http://localhost:8080/job/pipeline-analysis-model/100/spotbugs/",
                        "spotbugs",
                        "last-build"))
                .isNotEmpty()
                .contains("http://localhost:8080/job/pipeline-analysis-model/111/spotbugs");
        assertThat(navigator.getSameUrlForOtherBuild(
                        current,
                        "http://localhost:8080/job/pipeline-analysis-model/different-url",
                        "spotbugs",
                        "last-build"))
                .isEmpty();
    }

    @Test
    void shouldNavigateToSameBuild() {
        var navigator = new BuildResultNavigator();

        FreeStyleBuild current = mock(FreeStyleBuild.class);
        FreeStyleProject job = mock(FreeStyleProject.class);
        when(current.getParent()).thenReturn(job);
        when(current.getNumber()).thenReturn(100);
        when(current.getDisplayName()).thenReturn("#100");

        FreeStyleBuild lastBuild = mock(FreeStyleBuild.class);
        when(job.getShortUrl()).thenReturn("job/pipeline-analysis-model/");
        when(job.getLastBuild()).thenReturn(lastBuild);
        when(lastBuild.getDisplayName()).thenReturn("#111");
        when(lastBuild.getNumber()).thenReturn(111);
        when(lastBuild.getPreviousBuild()).thenReturn(current);

        assertThat(navigator.getSameUrlForOtherBuild(
                        current, "http://localhost:8080/job/pipeline-analysis-model/100/spotbugs/", "spotbugs", "#100"))
                .isNotEmpty()
                .contains("http://localhost:8080/job/pipeline-analysis-model/100/spotbugs");
        assertThat(navigator.getSameUrlForOtherBuild(
                        current, "http://localhost:8080/job/pipeline-analysis-model/100/spotbugs/", "spotbugs", "#111"))
                .isNotEmpty()
                .contains("http://localhost:8080/job/pipeline-analysis-model/111/spotbugs");
    }

    @Test
    void shouldNotFindBuildForUrl() {
        var navigator = new BuildResultNavigator();

        FreeStyleBuild current = mock(FreeStyleBuild.class);
        FreeStyleProject job = mock(FreeStyleProject.class);
        when(current.getParent()).thenReturn(job);
        when(current.getNumber()).thenReturn(100);

        FreeStyleBuild lastBuild = mock(FreeStyleBuild.class);
        when(job.getLastBuild()).thenReturn(lastBuild);
        when(lastBuild.getDisplayName()).thenReturn("last-build");
        when(lastBuild.getNumber()).thenReturn(111);

        assertThat(navigator.getSameUrlForOtherBuild(
                        current,
                        "http://localhost:8080/job/pipeline-analysis-model/100/spotbugs/",
                        "spotbugs",
                        "wrong-selection"))
                .isEmpty();
    }

    @Test
    void shouldNotFindBuildIfThereIsNoLastBuild() {
        var navigator = new BuildResultNavigator();

        FreeStyleBuild current = mock(FreeStyleBuild.class);
        FreeStyleProject job = mock(FreeStyleProject.class);
        when(current.getParent()).thenReturn(job);
        when(current.getNumber()).thenReturn(100);

        assertThat(navigator.getSameUrlForOtherBuild(
                        current,
                        "http://localhost:8080/job/pipeline-analysis-model/100/spotbugs/",
                        "spotbugs",
                        "wrong-selection"))
                .isEmpty();
    }
}
