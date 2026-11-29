package br.com.wakax.wakax_ecommerce.carrinho.api.request;

import lombok.Getter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Getter
public class AlterarQuantidadeItemCarrinhoRequest {
    @NotNull (message = "A quantidade a ser alterada não pode ser nula!")
    @Min(value = 1, message = "A quantidade mínima para alterar um item é 1")
    private Integer quantidade;
}
