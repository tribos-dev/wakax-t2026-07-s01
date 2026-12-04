package br.com.wakax.wakax_ecommerce.pedido.application.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.PedidoRepository;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Service
@RequiredArgsConstructor
@Log4j2
public class RelatorioVendasApplicationService implements RelatorioVendasService {
  static final int LIMITE_PADRAO = 10;
  static final int LIMITE_MINIMO = 1;
  static final int LIMITE_MAXIMO = 100;
  static final Set<StatusPedido> STATUS_CONTAM_COMO_VENDA =
      Set.of(StatusPedido.PAGO, StatusPedido.ENVIADO, StatusPedido.ENTREGUE);

  private final PedidoRepository pedidoRepository;

  @Override
  public List<ProdutoMaisVendidoResponse> buscaProdutosMaisVendidos(
      ProdutosMaisVendidosFilterRequest filtro) {
    log.debug("[start] RelatorioVendasApplicationService - buscaProdutosMaisVendidos");
    LocalDate dataInicio = converteData(filtro.getDataInicio());
    LocalDate dataFim = converteData(filtro.getDataFim());
    validaPeriodo(dataInicio, dataFim);
    int limite = resolveLimite(filtro.getLimite());

    LocalDateTime inicio = dataInicio.atStartOfDay();
    LocalDateTime fimExclusivo = dataFim.plusDays(1).atStartOfDay();

    List<ProdutoMaisVendidoResponse> ranking =
        pedidoRepository
            .buscaProdutosMaisVendidos(inicio, fimExclusivo, STATUS_CONTAM_COMO_VENDA, limite)
            .stream()
            .map(ProdutoMaisVendidoResponse::new)
            .toList();
    log.debug("[finish] RelatorioVendasApplicationService - buscaProdutosMaisVendidos");
    return ranking;
  }

  private LocalDate converteData(String data) {
    if (data == null || data.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(data.trim());
    } catch (DateTimeParseException e) {
      throw new APIException(HttpStatus.BAD_REQUEST, ErrorCode.PERIODO_INVALIDO);
    }
  }

  private void validaPeriodo(LocalDate dataInicio, LocalDate dataFim) {
    if (dataInicio == null || dataFim == null || dataInicio.isAfter(dataFim)) {
      throw new APIException(HttpStatus.BAD_REQUEST, ErrorCode.PERIODO_INVALIDO);
    }
  }

  private int resolveLimite(String limiteInformado) {
    if (limiteInformado == null || limiteInformado.isBlank()) {
      return LIMITE_PADRAO;
    }
    int limite;
    try {
      limite = Integer.parseInt(limiteInformado.trim());
    } catch (NumberFormatException e) {
      throw new APIException(
              HttpStatus.BAD_REQUEST, ErrorCode.LIMITE_INVALIDO, LIMITE_MINIMO, LIMITE_MAXIMO);
    }
    if (limite < LIMITE_MINIMO || limite > LIMITE_MAXIMO) {
      throw new APIException(
              HttpStatus.BAD_REQUEST, ErrorCode.LIMITE_INVALIDO, LIMITE_MINIMO, LIMITE_MAXIMO);
    }
    return limite;
  }
}
