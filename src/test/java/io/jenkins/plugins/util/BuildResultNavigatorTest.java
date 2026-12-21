package io.jenkins.plugins.util;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import hudson.PermalinkList;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.PermalinkProjectAction.Permalink;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link BuildResultNavigator}.
 *
 * @author Ullrich Hafner
 */
class BuildResultNavigatorTest {
    @Test
    void shouldNavigateFromAPermalinkInAFolderView() {
        var navigator = new BuildResultNavigator();
        var job = mock(FreeStyleProject.class);
        var current = mock(FreeStyleBuild.class);
        var selected = mock(FreeStyleBuild.class);
        when(current.getParent()).thenReturn(job);
        when(job.getShortUrl()).thenReturn("job/project/");
        when(selected.getNumber()).thenReturn(111);
        var link = mock(Permalink.class);
        when(link.getId()).thenReturn("lastSuccessfulBuild");
        var links = new PermalinkList();
        links.add(link);
        when(job.getPermalinks()).thenReturn(links);

        var prefix = "https://ci.example.org/job/project/lastSuccessfulBuild/coverage/job/team/view/QA/job/project/";
        assertThat(navigator.getSameUrlForOtherBuild(
                        current, prefix + "lastSuccessfulBuild/coverage/details?tab=all", "coverage", selected))
                .contains(prefix + "111/coverage");
        assertThat(navigator.getSameUrlForOtherBuild(current, "https://ci.example.org/other/", "coverage", selected))
                .isEmpty();
        assertThat(navigator.getSameUrlForOtherBuild(current, prefix + "unknown/coverage", "coverage", selected))
                .isEmpty();
        assertThat(navigator.getSameUrlForOtherBuild(
                        current, prefix + "lastSuccessfulBuild/coverage-extra", "coverage", selected))
                .isEmpty();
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
