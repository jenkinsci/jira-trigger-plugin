package com.ceilfors.jenkins.plugins.jiratrigger

import groovy.util.logging.Log

import javax.servlet.Filter
import javax.servlet.FilterChain
import javax.servlet.FilterConfig
import javax.servlet.ServletException
import javax.servlet.ServletRequest
import javax.servlet.ServletResponse
import java.util.logging.Level

/**
 * @author ceilfors
 */
@Log
class ExceptionLoggingFilter implements Filter {

    @Override
    void init(FilterConfig filterConfig) throws ServletException {
    }

    @SuppressWarnings('CatchThrowable')
    @Override
    void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response)
        } catch (Throwable e) {
            Throwable rootCause = rootCauseOf(e)
            if (rootCause instanceof JiraTriggerException) {
                logException(rootCause)
            }
            throw e
        }
    }

    /**
     * The deepest cause of the given throwable, or null when it has no cause -- matching what
     * ExceptionUtils.getRootCause used to return.
     */
    private static Throwable rootCauseOf(Throwable throwable) {
        Throwable cause = throwable.cause
        while (cause?.cause != null && !cause.cause.is(cause)) {
            cause = cause.cause
        }
        cause
    }

    private static void logException(JiraTriggerException e) {
        if (e.errorCode == JiraTriggerErrorCode.JIRA_NOT_CONFIGURED) {
            log.severe("JIRA is not configured in Jenkins Global Settings. Please set the ${e.attributes['config']}.")
        } else {
            log.log(Level.SEVERE, 'Hit JiraTriggerException! ' +
                    '(jira-trigger-plugin has failed to translate this exception to a human friendly error message, ' +
                    'please report a bug).', e)
        }
    }

    @Override
    void destroy() {
    }
}
