import { MapContainer, Marker, TileLayer, useMap } from 'react-leaflet'
import { useEffect } from 'react'
import './leafletIcon'

/** Bản đồ chỉ xem, một ghim: Admin đối chiếu vị trí khu trọ với địa chỉ (FA-01) */
export function PinMap({ lat, lng, className = 'pin-map' }: { lat: number; lng: number; className?: string }) {
  return (
    <MapContainer center={[lat, lng]} zoom={16} className={className} scrollWheelZoom={false}>
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      <FixSize lat={lat} lng={lng} />
      <Marker position={[lat, lng]} />
    </MapContainer>
  )
}

/** Bản đồ trong Drawer: tính lại kích thước khi Drawer mở xong, về đúng ghim khi đổi tin */
function FixSize({ lat, lng }: { lat: number; lng: number }) {
  const map = useMap()
  useEffect(() => {
    map.setView([lat, lng])
    const timer = setTimeout(() => map.invalidateSize(), 300)
    return () => clearTimeout(timer)
  }, [map, lat, lng])
  return null
}