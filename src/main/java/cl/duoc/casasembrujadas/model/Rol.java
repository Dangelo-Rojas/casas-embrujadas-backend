package cl.duoc.casasembrujadas.model;

// Los roles del sistema (Anexo 1 de la EP3):
//  - CLIENTE: solo accede a la tienda (comprar y ver sus pedidos)
//  - VENDEDOR: ve la lista y el detalle de productos y de órdenes; nada más
//  - ADMIN: acceso total
public enum Rol {
    CLIENTE,
    VENDEDOR,
    ADMIN
}
