import { Typography } from 'antd'
import L from 'leaflet'
import { Circle, MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet'
import { useEffect } from 'react'
import { Link } from 'react-router'
import type { RoomSummary } from '@/types/domain'
import { formatVnd } from '@/utils/format'
import './leafletIcon'

interface RoomMapProps {
  center: [number, number]
  radiusKm?: number
  rooms: RoomSummary[]
  /** Nhấp lên bản đồ để chọn tâm tìm kiếm mới */
  onPickCenter?: (latlng: [number, number]) => void
  className?: string
}

/** Bản đồ OpenStreetMap: vòng tròn bán kính tìm kiếm + marker cho từng phòng (FT-02, FT-03) */
export function RoomMap({ center, radiusKm, rooms, onPickCenter, className = 'room-map' }: RoomMapProps) {
  return (
    <MapContainer center={center} zoom={14} className={className} scrollWheelZoom>
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      <Recenter center={center} radiusKm={radiusKm} />
      {onPickCenter && <ClickToPick onPick={onPickCenter} />}
      {radiusKm != null && (
        <Circle center={center} radius={radiusKm * 1000} pathOptions={{ color: '#1677ff', fillOpacity: 0.08 }} />
      )}
      {rooms.map((room) => (
        <Marker key={room.id} position={[room.latitude, room.longitude]}>
          <Popup>
            <Typography.Text strong>{room.title}</Typography.Text>
            <br />
            {formatVnd(room.price)} / tháng · {room.areaM2} m²
            {room.distanceKm != null && <> · cách {room.distanceKm.toFixed(1)} km</>}
            <br />
            <Link to={`/rooms/${room.id}`}>Xem chi tiết</Link>
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  )
}

/** Đưa bản đồ về tâm mới; nếu có bán kính thì zoom vừa khít vòng tròn */
function Recenter({ center, radiusKm }: { center: [number, number]; radiusKm?: number }) {
  const map = useMap()
  useEffect(() => {
    if (radiusKm != null) map.fitBounds(L.latLng(center).toBounds(radiusKm * 2000), { padding: [16, 16] })
    else map.setView(center)
  }, [map, center, radiusKm])
  return null
}

function ClickToPick({ onPick }: { onPick: (latlng: [number, number]) => void }) {
  useMapEvents({ click: (e) => onPick([e.latlng.lat, e.latlng.lng]) })
  return null
}
