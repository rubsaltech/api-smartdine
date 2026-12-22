-- KDS-01 station routing needs to know which kitchen station prepares each product.
alter table product add column default_station varchar(30) not null default 'KITCHEN';
