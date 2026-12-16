package com.checktime.holiday;

/**
 * Municipio de Espana segun el INE.
 *
 * @param code       codigo INE de 5 digitos (provincia + municipio)
 * @param name       nombre para mostrar
 * @param province   provincia
 * @param community  comunidad o ciudad autonoma
 * @param regionCode codigo ISO 3166-2 de la comunidad (p. ej. ES-MD)
 */
public record Municipality(String code, String name, String province, String community, String regionCode) {
}
