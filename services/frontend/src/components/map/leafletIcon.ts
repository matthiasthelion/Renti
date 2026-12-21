import L from 'leaflet'
import iconRetinaUrl from 'leaflet/dist/images/marker-icon-2x.png'
import iconUrl from 'leaflet/dist/images/marker-icon.png'
import shadowUrl from 'leaflet/dist/images/marker-shadow.png'

// Vite đổi tên file ảnh khi build nên icon mặc định của Leaflet bị mất; gán lại đường dẫn đúng.
L.Icon.Default.mergeOptions({ iconRetinaUrl, iconUrl, shadowUrl })
