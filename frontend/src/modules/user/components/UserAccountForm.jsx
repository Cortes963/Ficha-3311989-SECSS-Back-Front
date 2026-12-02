/* eslint-disable react-hooks/set-state-in-effect */
import { useState, useEffect } from 'react';
import { PASSWORD_HELP_TEXT, PASSWORD_PATTERN } from '@/modules/auth/passwordValidation';

export const UserAccountForm = ({ initialData = null, readOnly = false, mode = 'registro', onSubmit = null }) => {
  const isReadOnly = readOnly || mode === 'consulta';
  const documentReadOnly = isReadOnly || Boolean(initialData);
  
  const [formData, setFormData] = useState({
    tipoDoc: 'CC',
    documento: '',
    nombre1: '',
    nombre2: '',
    apellido1: '',
    apellido2: '',
    telefono: '',
    correo: '',
    password: ''
  });

  // Efecto vital corregido y adaptado estrictamente al esquema db.json
  useEffect(() => {
    if (initialData) {
      // Segmentamos el string "nombre_completo" de la base de datos
      const nombrespartes = initialData.nombre_completo ? initialData.nombre_completo.split(' ') : [];
      
      setFormData({
        // Mapeo adaptado a snake_case de la base de datos
        tipoDoc: initialData.tipo_documento || 'CC',
        documento: initialData.numero_documento || '',
        telefono: initialData.n_celular || '',
        correo: initialData.correo || '',
        password: initialData.password || '',
        estado: initialData.estado === undefined ? true : Boolean(initialData.estado),
        fechaCreacion: initialData.cuenta_created_at || initialData.created_at || initialData.fecha_creacion || '—',
        
        // Distribución inteligente de la cadena nombre_completo
        nombre1: initialData.primer_nombre || nombrespartes[0] || '',
        nombre2: initialData.segundo_nombre || (nombrespartes.length === 4 ? nombrespartes[1] : ''),
        apellido1: initialData.primer_apellido || (nombrespartes.length === 4 ? nombrespartes[2] : nombrespartes[1] || ''),
        apellido2: initialData.segundo_apellido || (nombrespartes.length === 4 ? nombrespartes[3] : nombrespartes[2] || '')
      });
    }
  }, [initialData]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData(prev => ({ ...prev, [name]: value }));
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (onSubmit) {
      // Se mandan los 4 campos ya separados tal cual los captura el
      // formulario. Antes se armaba "nombre_completo" acá y RegisterPage.jsx
      // lo volvía a partir por espacios — eso rompe en cuanto falta el
      // segundo nombre o el segundo apellido (todo se corre de posición).
      const dataParaServidor = {
        tipo_documento: formData.tipoDoc,
        numero_documento: formData.documento,
        primer_nombre: formData.nombre1,
        segundo_nombre: formData.nombre2 || null,
        primer_apellido: formData.apellido1,
        segundo_apellido: formData.apellido2 || null,
        n_celular: formData.telefono,
        correo: formData.correo,
        password: formData.password
      };

      onSubmit(dataParaServidor);
    }
  };

  return (
    <div className="card shadow-sm border-0 mb-4 animate__animated animate__fadeIn">
      <div className="card-header bg-secss-main text-white p-3">
        <h4 className="m-0 text-white">
        <i className="bi bi-person-plus-fill me-2"></i> Datos de la Cuenta
       </h4>
      </div>
      <div className="card-body p-4">
        <form className="row g-4" onSubmit={handleSubmit}>
          
          <div className="col-lg-6 pe-lg-4 border-end">
            <h5 className="section-title text-success mb-3">
              <i className="bi bi-card-id me-2"></i>Datos Personales
            </h5>
            
            <div className="row g-2 mb-3">
              <div className="col-md-4">
                <label className="form-label small fw-bold">Tipo Doc.</label>
                <select className="form-select" name="tipoDoc" value={formData.tipoDoc} onChange={handleChange} disabled={documentReadOnly}>
                  <option value="CC">C.C.</option>
                  <option value="TI">T.I.</option>
                  <option value="CE">C.E.</option>
                  <option value="PEP">P.E.P.</option>
                  <option value="PPT">P.P.T.</option>
                </select>
              </div>
              <div className="col-md-8">
                <label className="form-label small fw-bold">Número de Documento</label>
                <input type="text" className="form-control" name="documento" value={formData.documento} onChange={handleChange} disabled={documentReadOnly} required={!isReadOnly} />
              </div>
            </div>

            <div className="row mb-3">
              <div className="col-md-6">
                <label className="form-label small fw-bold">Primer Nombre</label>
                <input type="text" className="form-control" name="nombre1" value={formData.nombre1} onChange={handleChange} disabled={isReadOnly} required={!isReadOnly} />
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-bold">Segundo Nombre</label>
                <input type="text" className="form-control" name="nombre2" value={formData.nombre2} onChange={handleChange} disabled={isReadOnly} />
              </div>
            </div>

            <div className="row mb-3">
              <div className="col-md-6">
                <label className="form-label small fw-bold">Primer Apellido</label>
                <input type="text" className="form-control" name="apellido1" value={formData.apellido1} onChange={handleChange} disabled={isReadOnly} required={!isReadOnly} />
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-bold">Segundo Apellido</label>
                <input type="text" className="form-control" name="apellido2" value={formData.apellido2} onChange={handleChange} disabled={isReadOnly} />
              </div>
            </div>

            {initialData && <div className="mb-3">
              <label className="form-label small fw-bold">Estado</label>
              <input className="form-control" value={formData.estado ? 'Activo' : 'Inactivo'} readOnly />
            </div>}
            {initialData && <div className="mb-3">
              <label className="form-label small fw-bold">Fecha de creación</label>
              <input className="form-control" value={formData.fechaCreacion || '—'} readOnly />
            </div>}
            <div className="mb-3">
              <label className="form-label small fw-bold">Teléfono de Contacto</label>
              <input type="tel" className="form-control" name="telefono" value={formData.telefono} onChange={handleChange} disabled={isReadOnly} required={!isReadOnly} />
            </div>
          </div>

          <div className="col-lg-6 ps-lg-4">
            <h5 className="section-title text-primary mb-3">
              <i className="bi bi-shield-lock me-2"></i>Credenciales de Cuenta
            </h5>
            
            <div className="p-4 bg-light border rounded">
              <div className="mb-3">
                <label className="form-label small fw-bold">Correo Electrónico</label>
                <input type="email" className="form-control" name="correo" value={formData.correo} onChange={handleChange} disabled={isReadOnly} required={!isReadOnly} />
              </div>

              {!isReadOnly && !initialData && (
                <div className="mb-3">
                  <label className="form-label small fw-bold">Contraseña de Acceso</label>
                  <input type="password" className="form-control" name="password" value={formData.password} onChange={handleChange} disabled={readOnly} required={!readOnly} minLength={8} pattern={PASSWORD_PATTERN} title={PASSWORD_HELP_TEXT} />
                  <small className="text-muted">{PASSWORD_HELP_TEXT}</small>
                </div>
              )}
            </div>
          </div>

          {!isReadOnly && (
            <div className="col-12 text-center mt-4">
              <button type="submit" className="btn btn-primary px-5 py-2 fw-bold shadow-sm">
                <i className="bi bi-save me-2"></i> GUARDAR USUARIO Y CUENTA
              </button>
            </div>
          )}

        </form>
      </div>
    </div>
  );
};