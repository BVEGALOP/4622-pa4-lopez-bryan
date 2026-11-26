package com.isil.edu.pe.spedidos.service;

public interface PedidoRevisionService {

  void registrarRevision(long pedidoId, String observacion);

  boolean registrarRevisionProgramatica(long pedidoId, String observacion);

}
