package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionesResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/supervision/pedidos")
public class SupervisionPedidosController {

  private final PedidoRevisionService pedidoRevisionService;
  private final PedidoReporteClient pedidoReporteClient;

  public SupervisionPedidosController(PedidoRevisionService pedidoRevisionService,
      PedidoReporteClient pedidoReporteClient) {
    this.pedidoRevisionService = pedidoRevisionService;
    this.pedidoReporteClient = pedidoReporteClient;
  }

  @GetMapping
  public String listarSupervision(
      @RequestParam(name = "estado", defaultValue = "ALL") String estado,
      Model model) {
    try {
      List<PedidoRevisionResponse> pedidos = pedidoReporteClient.listarRevisiones(estado);
      EstadisticasRevisionesResponse estadisticas = pedidoReporteClient.obtenerEstadisticasRevisiones();
      model.addAttribute("pedidos", pedidos);
      model.addAttribute("estadisticas", estadisticas);
      model.addAttribute("servicioDisponible", true);
    } catch (PedidoReporteNoDisponibleException e) {
      model.addAttribute("servicioDisponible", false);
      model.addAttribute("mensajeAdvertencia",
          "El servicio pedidos-reportes-service (puerto 8083) no se encuentra disponible. No se pudieron sincronizar los datos remotos.");
      model.addAttribute("pedidos", List.of());
      model.addAttribute("estadisticas", new EstadisticasRevisionesResponse(0, 0, 0, 0.0));
    }

    model.addAttribute("estadoFiltro", estado);
    return "supervision-pedidos";
  }

  @PostMapping("/{id}/revisar")
  public String revisarPedido(
      @PathVariable("id") long id,
      @RequestParam("observacion") String observacion,
      RedirectAttributes redirectAttributes) {
    try {
      pedidoRevisionService.registrarRevision(id, observacion);
      redirectAttributes.addFlashAttribute("mensajeExito",
          "Revisión del pedido #" + id + " registrada exitosamente.");
    } catch (PedidoException e) {
      redirectAttributes.addFlashAttribute("mensajeError", e.getMessage());
    } catch (Exception e) {
      redirectAttributes.addFlashAttribute("mensajeError",
          "Ocurrió un error inesperado al procesar la revisión del pedido.");
    }
    return "redirect:/supervision/pedidos";
  }
}
