package com.br.backend.viamedia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada da API da Via Media, a plataforma portuguesa que liga empresas de publicidade,
 * frotas TVDE e motoristas independentes em campanhas de publicidade em viaturas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootApplication
public class ViaMediaApplication {

	public static void main(String[] args) {
		SpringApplication.run(ViaMediaApplication.class, args);
	}

}
