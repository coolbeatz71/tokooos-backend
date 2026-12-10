package com.tokooos.shared.presentation.http;

import com.tokooos.shared.kernel.Locales;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

/**
 * Decides which language a request is answered in.
 *
 * <p>
 * Negotiated from what the client asked for, not from anything stored. A
 * caller who has signed in nowhere still reads their own language, and a
 * caller who changes device does not have to set it again.
 *
 * <p>
 * A language this product does not speak resolves to the default rather than
 * to the server's own, which would make the answer depend on where the
 * instance happens to run.
 */
@Configuration(proxyBeanMethods = false)
public class LocaleConfiguration {

    /**
     * Resolves the language a request is answered in.
     *
     * @return the resolver the framework consults on every request
     */
    @Bean
    LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver negotiated = new AcceptHeaderLocaleResolver();

        negotiated.setSupportedLocales(Locales.SUPPORTED);
        negotiated.setDefaultLocale(Locales.DEFAULT);

        return negotiated;
    }
}
