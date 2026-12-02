package br.com.wakax.wakax_ecommerce.pedido.application.api.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProdutosMaisVendidosFilterRequest {

  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
  private LocalDate dataInicio;

  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
  private LocalDate dataFim;

  private Integer limite;
}
