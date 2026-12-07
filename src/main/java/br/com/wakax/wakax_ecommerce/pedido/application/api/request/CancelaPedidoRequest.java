package br.com.wakax.wakax_ecommerce.pedido.application.api.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CancelaPedidoRequest {
  @NotBlank(message = "{validacao.motivo.cancelamento}")
  @Size(max = 255)
  private String motivo;
}
