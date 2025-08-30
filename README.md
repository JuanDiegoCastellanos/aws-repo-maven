# Mobilcash - Internal AWS Maven Wagon

Este fork es mantenido por Mobilcash y es de uso interno.

Este repositorio contiene un cliente/wagon para publicar artefactos Maven en
repositorios S3. El uso y distribución de este código está limitado a
iniciativas internas de Mobilcash y requiere autorización expresa para
ser compartido fuera de la organización.

## Uso interno
Sigue los mismos pasos técnicos que la versión upstream, pero solo utilízalo
con credenciales y buckets administrados por Mobilcash.

- Configura la extensión del build en el `pom.xml` del proyecto si es
  necesario para publicar artefactos.
- Define los repositorios de `distributionManagement` con el esquema `s3://`.
- Proporciona credenciales a través de variables de entorno de Mobilcash o
  mediante la configuración segura del gestor de secretos corporativo.

Ejemplo resumido (interno):

```xml
<distributionManagement>
  <repository>
    <id>mobilcash-release</id>
    <url>s3://mobilcash-internal/release</url>
  </repository>
</distributionManagement>
```

## Términos
Este proyecto y su documentación son propiedad de Mobilcash. No pueden ser
redistribuidos ni publicados fuera de la organización sin autorización.

Para preguntas sobre permisos, integración o buckets internos, contacta a
soporte-dev@mobil-cash.com o al equipo de infraestructura.

[nota]: La documentación técnica original (upstream) puede mencionarse en
archivos específicos; cualquier referencia a proyectos externos debe
considerarse con fines de desarrollo y no implica que el repositorio esté
bajo una licencia pública.

