package br.com.wakax.wakax_ecommerce.cliente.infra;

import java.util.Locale;

import javax.persistence.criteria.*;

import org.springframework.data.jpa.domain.Specification;

import br.com.wakax.wakax_ecommerce.cliente.domain.Cliente;

public class ClienteSpecification {

    public static Specification<Cliente> comFiltros(String nome, String email, String cpf) {
        return (root, query, cb) -> {
            boolean isCount = query.getResultType().equals(Long.class);

            Join<?, ?> pessoa;
            Join<?, ?> emails = null;

            if (isCount) {
                pessoa = root.join("pessoa", JoinType.INNER);
                if (email != null) {
                    emails = pessoa.join("emails", JoinType.LEFT);
                }
            } else {
                Fetch<?, ?> pessoaFetch = root.fetch("pessoa", JoinType.INNER);
                Fetch<?, ?> emailsFetch = pessoaFetch.fetch("emails", JoinType.LEFT);
                pessoa = (Join<?, ?>) pessoaFetch;
                if (email != null) {
                    emails = (Join<?, ?>) emailsFetch;
                }
                query.distinct(true);
            }

            Predicate predicate = cb.conjunction();

            if (cpf != null) {
                predicate = cb.and(predicate, cb.equal(pessoa.get("cpfCnpj"), cpf));
            }
            if (email != null) {
                predicate = cb.and(predicate,
                        cb.equal(cb.lower(emails.as(String.class)), email.toLowerCase(Locale.ROOT)));
            }
            if (nome != null && !nome.isBlank()) {
                predicate = cb.and(predicate,
                        cb.like(cb.lower(pessoa.get("nome")), "%" + nome.toLowerCase(Locale.ROOT) + "%"));
            }

            return predicate;
        };
    }
}