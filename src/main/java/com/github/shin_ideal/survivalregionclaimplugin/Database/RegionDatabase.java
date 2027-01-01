/*
 * SurvivalRegionClaimPlugin, Claim Region with diamonds in Minecraft
 * Copyright (C) 2024  Shin-Ideal
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.shin_ideal.survivalregionclaimplugin.Database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class RegionDatabase {

    private final File databaseFile;
    private Connection connection;

    public RegionDatabase(File dataFolder) {
        this.databaseFile = new File(dataFolder, "regions.db");
    }

    public synchronized void connect() throws SQLException, ClassNotFoundException {
        File parentDir = databaseFile.getParentFile();
        if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs()) {
            throw new SQLException("Failed to create plugin data directory: " + parentDir.getAbsolutePath());
        }
        Class.forName("org.sqlite.JDBC");
        connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS claimed_regions (" +
                            "world_name TEXT NOT NULL, " +
                            "region_name TEXT NOT NULL, " +
                            "PRIMARY KEY (world_name, region_name)" +
                            ")"
            );
        }
    }

    private synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                connect();
            } catch (ClassNotFoundException e) {
                throw new SQLException("SQLite JDBC driver not found.", e);
            }
        }
        return connection;
    }

    public synchronized void close() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ignored) {
            } finally {
                connection = null;
            }
        }
    }

    public synchronized boolean addRegion(String worldName, String regionName) throws SQLException {
        String sql = "INSERT OR IGNORE INTO claimed_regions (world_name, region_name) VALUES (?, ?)";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, worldName);
            statement.setString(2, normalizeRegionName(regionName));
            return statement.executeUpdate() > 0;
        }
    }

    public synchronized boolean removeRegion(String worldName, String regionName) throws SQLException {
        String sql = "DELETE FROM claimed_regions WHERE world_name = ? AND region_name = ?";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, worldName);
            statement.setString(2, normalizeRegionName(regionName));
            return statement.executeUpdate() > 0;
        }
    }

    public synchronized boolean isClaimedRegion(String worldName, String regionName) throws SQLException {
        String sql = "SELECT 1 FROM claimed_regions WHERE world_name = ? AND region_name = ? LIMIT 1";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, worldName);
            statement.setString(2, normalizeRegionName(regionName));
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public synchronized Set<String> getClaimedRegions(String worldName) throws SQLException {
        String sql = "SELECT region_name FROM claimed_regions WHERE world_name = ?";
        Set<String> regions = new LinkedHashSet<>();
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, worldName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    regions.add(resultSet.getString("region_name"));
                }
            }
        }
        return regions;
    }

    private String normalizeRegionName(String regionName) {
        return regionName.toLowerCase(Locale.ROOT);
    }
}
