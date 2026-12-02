import { useEffect, useState } from 'react';
import { storageUrl } from '@/utils/media';
import './imageCarousel.css';

/** Galería ampliable y navegable de imágenes almacenadas en /storage. */
export const ImageCarousel = ({ images, initialIndex = 0, onClose }) => {
  const [index, setIndex] = useState(initialIndex);
  const current = images[index];

  useEffect(() => {
    const onKeyDown = (event) => {
      if (event.key === 'Escape') onClose();
      if (event.key === 'ArrowRight') setIndex((value) => (value + 1) % images.length);
      if (event.key === 'ArrowLeft') setIndex((value) => (value - 1 + images.length) % images.length);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [images.length, onClose]);

  if (!current) return null;
  const move = (step) => setIndex((value) => (value + step + images.length) % images.length);

  return (
    <div className="image-carousel-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
      <section className="image-carousel-dialog" role="dialog" aria-modal="true" aria-label={`Visor de imágenes: ${current.label}`}>
        <header className="image-carousel-header">
          <div><strong>{current.label}</strong><small>{index + 1} de {images.length}</small></div>
          <button type="button" className="image-carousel-close" aria-label="Cerrar visor" onClick={onClose}>×</button>
        </header>
        <div className="image-carousel-stage">
          {images.length > 1 && <button type="button" className="image-carousel-arrow previous" aria-label="Imagen anterior" onClick={() => move(-1)}>‹</button>}
          <img src={storageUrl(current.src)} alt={current.label} />
          {images.length > 1 && <button type="button" className="image-carousel-arrow next" aria-label="Imagen siguiente" onClick={() => move(1)}>›</button>}
        </div>
        {images.length > 1 && <nav className="image-carousel-thumbnails" aria-label="Seleccionar imagen">
          {images.map((item, itemIndex) => <button key={`${item.label}-${itemIndex}`} type="button" className={itemIndex === index ? 'selected' : ''} aria-label={`Ver ${item.label}`} aria-current={itemIndex === index} onClick={() => setIndex(itemIndex)}>
            <img src={storageUrl(item.src)} alt="" />
          </button>)}
        </nav>}
      </section>
    </div>
  );
};
