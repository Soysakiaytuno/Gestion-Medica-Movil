
# Configuración de perfiles en Firebase

## Autenticación
- Firebase Authentication con correo y contraseña.
- Médicos: cuentas creadas manualmente desde Firebase Console, con su documento en `perfiles`.
- Pacientes: pueden crear su propia cuenta desde la app ("Crear cuenta" en el login).
  - Deben usar el mismo correo con el que el médico registró su ficha.
  - Deben verificar el correo con el enlace que envía Firebase antes de ingresar.
- Los pacientes creados antes de este flujo (por ejemplo, el paciente de demostración)
  siguen funcionando con su documento en `perfiles`.

## Cloud Firestore
Colección: `perfiles`

Cada documento utiliza el UID de Firebase Authentication.

### Médico
- nombre: string
- correo: string
- rol: "MEDICO"
- activo: true

### Paciente (perfil creado manualmente)
- nombre: string
- correo: string
- rol: "PACIENTE"
- activo: true
- pacienteId: "paciente-josue-01"

### Paciente que creó su propia cuenta
- No tiene documento en `perfiles`; la app no escribe en Firestore.
- Al iniciar sesión, `api-medica` (operación `vincular_cuenta`) comprueba que el
  correo de la cuenta esté verificado y busca en la tabla `pacientes` de Supabase
  la ficha con ese mismo email (sin distinguir mayúsculas).
- Si existe exactamente una ficha con ese correo, la cuenta se trata como ese
  paciente en todas las operaciones. Si no existe, la app muestra que la cuenta
  aún no está vinculada.
- El vínculo no se guarda: se resuelve en cada consulta con el correo verificado.
  Si el médico corrige el email de la ficha, el paciente debe usar ese correo.

## Seguridad
Las reglas están guardadas en `firestore.rules` y no cambian con este flujo.
Solo se permite leer el perfil propio.
Las escrituras desde la aplicación están prohibidas.

Los perfiles de médicos se administran desde Firebase Console.
La verificación del correo es obligatoria para vincular una cuenta con una ficha:
evita que alguien se registre con el correo de otro paciente.

No almacenar contraseñas ni tokens en el repositorio.

## Despliegue del registro de pacientes
- Firebase Console: método de acceso "Correo electrónico/contraseña" habilitado.
  Opcional: plantilla del correo de verificación en español (Authentication → Templates).
- Supabase: desplegar la función actualizada con `supabase functions deploy api-medica`.
  No requiere migraciones ni cambios en las tablas.
- Mientras la función no esté desplegada, el paciente puede crear y verificar su
  cuenta, pero al iniciar sesión verá que la vinculación todavía no está disponible.
